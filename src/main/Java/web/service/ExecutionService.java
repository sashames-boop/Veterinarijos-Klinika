package web.service;
import jakarta.persistence.*;
import models.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import web.dto.ExecutionDTOs.*;
import javax.imageio.ImageIO;
import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class ExecutionService {
    @PersistenceContext private EntityManager em;
    @Value("${app.upload-dir:uploads}") private String uploadDirectory;
    private final BookingAccess access;
    public ExecutionService(BookingAccess access) { this.access = access; }

    public ExecutionResponse get(User user, Integer id) { return response(access.read(user,id,LockModeType.NONE)); }
    @Transactional public ExecutionResponse start(User user, Integer id) {
        Registration r=access.read(user,id,LockModeType.PESSIMISTIC_WRITE);access.requireWorker(user,r);
        r.startExecution();return response(r);
    }
    @Transactional public ExecutionResponse complete(User user, Integer id) {
        Registration r=access.read(user,id,LockModeType.PESSIMISTIC_WRITE);access.requireWorker(user,r);
        r.finishExecution();return response(r);
    }
    @Transactional public ExecutionResponse update(User user, Integer id, ExecutionRequest request) {
        Registration r=access.read(user,id,LockModeType.PESSIMISTIC_WRITE);access.requireWorker(user,r);
        if(r.getStatus()!=RegistrationStatus.IN_PROGRESS)throw new IllegalStateException("Service must be in progress.");
        if(request.distanceKm()!=null&&(!Double.isFinite(request.distanceKm())||request.distanceKm()<0))
            throw new IllegalArgumentException("Distance must be finite and nonnegative.");
        if(request.distanceKm()!=null&&r.getService()!=null&&r.getService().getType()!=ServiceType.WALKING)
            throw new IllegalArgumentException("Distance is only recorded for walking services.");
        r.setActions(request.actions());r.setDistanceKm(request.distanceKm());r.setFed(request.fed());
        return response(r);
    }
    public List<IncidentEntry> incidents(User user,Integer id) {
        access.read(user,id,LockModeType.NONE);
        return em.createQuery("SELECT i FROM Incident i WHERE i.registration.id = :id ORDER BY i.registrationDate, i.id",Incident.class)
                .setParameter("id",id).getResultList().stream().map(this::incident).toList();
    }
    @Transactional public IncidentEntry addIncident(User user,Integer id,IncidentRequest request) {
        Registration r=access.read(user,id,LockModeType.PESSIMISTIC_WRITE);access.requireWorker(user,r);
        if(r.getStatus()!=RegistrationStatus.IN_PROGRESS)throw new IllegalStateException("Service must be in progress.");
        Incident i=new Incident(LocalDateTime.now(),LocalDateTime.now(),IncidentStatus.CREATED,request.comment().trim());
        i.setRegistration(r);em.persist(i);em.flush();return incident(i);
    }
    public List<PhotoResponse> photos(User user,Integer id) {
        access.read(user,id,LockModeType.NONE);
        return em.createQuery("SELECT p FROM RegistrationPhoto p WHERE p.registration.id = :id AND p.active = true ORDER BY p.createdAt, p.id",RegistrationPhoto.class)
                .setParameter("id",id).getResultList().stream().map(this::photo).toList();
    }
    @Transactional public PhotoResponse upload(User user,Integer id,MultipartFile file) {
        Registration r=access.read(user,id,LockModeType.PESSIMISTIC_WRITE);access.requireWorker(user,r);
        if(r.getStatus()!=RegistrationStatus.IN_PROGRESS)throw new IllegalStateException("Service must be in progress.");
        if(file==null||file.isEmpty()||file.getSize()>5*1024*1024)throw new IllegalArgumentException("Choose a JPEG or PNG image up to 5 MB.");
        String format;
        try(var input=file.getInputStream();var stream=ImageIO.createImageInputStream(input)) {
            if(stream==null)throw new IllegalArgumentException("Invalid image.");
            var readers=ImageIO.getImageReaders(stream);
            if(!readers.hasNext())throw new IllegalArgumentException("Invalid image.");
            var reader=readers.next();
            try {
                reader.setInput(stream);
                format=reader.getFormatName().toLowerCase(Locale.ROOT);
                int w=reader.getWidth(0),h=reader.getHeight(0);
                if(!List.of("jpeg","jpg","png").contains(format)||w<=0||h<=0||(long)w*h>16000000)
                    throw new IllegalArgumentException("Choose a JPEG or PNG image up to 16 megapixels.");
                reader.read(0);
            } finally { reader.dispose(); }
        } catch(IOException e) { throw new IllegalArgumentException("Cannot read image."); }
        String extension=format.equals("png")?"png":"jpg";
        Path path=root().resolve(UUID.randomUUID()+"."+extension);
        try {
            Files.createDirectories(root());
            try(var input=file.getInputStream()){Files.copy(input,path);}
            RegistrationPhoto photo=new RegistrationPhoto();photo.setRegistration(r);
            photo.setUploadedBy(em.getReference(User.class,user.getId()));photo.setFilename(path.getFileName().toString());
            photo.setContentType(extension.equals("png")?"image/png":"image/jpeg");
            em.persist(photo);em.flush();return photo(photo);
        } catch(IOException|RuntimeException e) {
            try { Files.deleteIfExists(path); } catch(IOException ignored) {}
            if(e instanceof RuntimeException runtime)throw runtime;
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,"Could not store photo.");
        }
    }
    private Path root(){return Path.of(uploadDirectory).toAbsolutePath().normalize();}
    private RegistrationPhoto requirePhoto(User user,Integer id) {
        RegistrationPhoto photo=em.find(RegistrationPhoto.class,id);
        if(photo==null||!photo.isActive())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Photo not found.");
        access.read(user,photo.getRegistration().getId(),LockModeType.NONE);return photo;
    }
    public record PhotoFile(Resource resource,String contentType) {}
    public PhotoFile file(User user,Integer id) {
        RegistrationPhoto photo=requirePhoto(user,id);
        Path path=root().resolve(photo.getFilename()).normalize();
        if(!path.startsWith(root())||!Files.isRegularFile(path))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Photo not found.");
        return new PhotoFile(new FileSystemResource(path),photo.getContentType());
    }
    @Transactional public void deletePhoto(User user,Integer id) {
        RegistrationPhoto photo=requirePhoto(user,id);
        if(!(user instanceof Admin)&&!photo.getUploadedBy().getId().equals(user.getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Photo deletion denied.");
        photo.setActive(false);
    }
    private PhotoResponse photo(RegistrationPhoto p) {
        return new PhotoResponse(p.getId(),p.getRegistration().getId(),p.getUploadedBy().getId(),p.getUploadedBy().getName(),
                "/api/photos/"+p.getId(),p.getCreatedAt());
    }
    private IncidentEntry incident(Incident i) {
        return new IncidentEntry(i.getId(),i.getRegistration().getId(),i.getComment(),i.getStatus(),i.getRegistrationDate(),i.getModificationDate());
    }
    private ExecutionResponse response(Registration r) {
        return new ExecutionResponse(r.getId(),r.getStatus(),r.getStartedAt(),r.getFinishedAt(),r.getActions(),r.getDistanceKm(),r.getFed());
    }
}
