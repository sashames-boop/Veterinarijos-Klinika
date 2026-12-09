package web.service;
import jakarta.persistence.*;
import models.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import web.dto.CompanyDTOs.*;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class CompanyService {
    @PersistenceContext private EntityManager em;
    private final BookingAccess access;
    public CompanyService(BookingAccess access){this.access=access;}
    private boolean manages(User u,Company c){return u instanceof Manager&&c.getManager().getId().equals(u.getId());}
    public List<CompanyResponse> list(User user){
        access.checkUser(user);
        return em.createQuery("SELECT c FROM Company c ORDER BY c.name, c.id",Company.class).getResultList().stream()
                .filter(c->user instanceof Admin||manages(user,c)||!(user instanceof Manager)&&c.isActive())
                .map(this::response).toList();
    }
    private Company require(User user,Integer id){
        access.checkUser(user);Company c=em.find(Company.class,id);
        if(c==null||!(user instanceof Admin)&&!(user instanceof Manager?manages(user,c):c.isActive()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Company not found.");
        return c;
    }
    public CompanyResponse get(User user,Integer id){return response(require(user,id));}
    @Transactional public CompanyResponse coordinates(User user,Integer id,CoordinatesRequest request){
        Company c=require(user,id);
        if(!(user instanceof Admin)&&!manages(user,c))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Company update denied.");
        if(!Double.isFinite(request.latitude())||!Double.isFinite(request.longitude())
                ||Math.abs(request.latitude())>90||Math.abs(request.longitude())>180)
            throw new IllegalArgumentException("Invalid coordinates.");
        em.lock(c,LockModeType.PESSIMISTIC_WRITE);c.setLatitude(request.latitude());c.setLongitude(request.longitude());
        return response(c);
    }
    private CompanyResponse response(Company c){
        return new CompanyResponse(c.getId(),c.getName(),c.getCity(),c.getAddress(),c.isActive(),c.getLatitude(),c.getLongitude());
    }
}
