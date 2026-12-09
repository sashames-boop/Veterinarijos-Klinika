package web.service;
import hibernate.RegistrationAvailability;
import jakarta.persistence.*;
import models.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import web.dto.CareServiceDTOs.*;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class CareServiceService {
    private final web.repository.CareServiceRepository services;
    @PersistenceContext private EntityManager em;
    public CareServiceService(web.repository.CareServiceRepository services){this.services=services;}
    private void checkUser(User user){
        if(user==null||user.isBlocked()||!(user instanceof Admin||user instanceof Client||user instanceof Manager||user instanceof Vet||user instanceof Groomer))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Service access denied.");
    }
    private List<CareService> visible(User user){
        if(user instanceof Admin)return services.findAll();
        if(user instanceof Client)return services.findByActiveTrueAndCompany_ActiveTrue();
        if(user instanceof Manager)return services.findByCompany_Manager_Id(user.getId());
        return services.findDistinctByEmployees_Id(user.getId());
    }
    private CareService require(User user,Integer id){
        checkUser(user);
        CareService s=services.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Service not found."));
        boolean allowed=user instanceof Admin||user instanceof Client&&s.isActive()&&s.getCompany().isActive()
                ||user instanceof Manager&&s.getCompany().getManager().getId().equals(user.getId())
                ||(user instanceof Vet||user instanceof Groomer)&&s.getEmployees().stream().anyMatch(e->e.getId().equals(user.getId()));
        if(!allowed)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Service not found.");
        return s;
    }
    public List<CareServiceResponse> getServices(User user,ServiceSearch f){
        checkUser(user);validate(f);
        String name=f.name()==null?"":f.name().trim().toLowerCase(Locale.ROOT);
        List<CareServiceResponse> result=new ArrayList<>();
        for(CareService s:visible(user)){
            if(!s.getName().toLowerCase(Locale.ROOT).contains(name)||f.type()!=null&&s.getType()!=f.type()
                    ||f.minPrice()!=null&&s.getPrice().compareTo(f.minPrice())<0
                    ||f.maxPrice()!=null&&s.getPrice().compareTo(f.maxPrice())>0
                    ||f.city()!=null&&!f.city().isBlank()&&(s.getCompany().getCity()==null||!s.getCompany().getCity().equalsIgnoreCase(f.city().trim()))
                    ||f.petType()!=null&&!s.getPetTypes().contains(f.petType())
                    ||f.petSize()!=null&&!s.getPetSizes().contains(f.petSize())
                    ||f.minDurationMinutes()!=null&&s.getDurationMinutes()<f.minDurationMinutes()
                    ||f.maxDurationMinutes()!=null&&s.getDurationMinutes()>f.maxDurationMinutes()
                    ||f.location()!=null&&s.getLocation()!=f.location())continue;
            CareServiceResponse r=response(user,s,f.latitude(),f.longitude(),f.date(),f.time());
            if(f.maxDistanceKm()!=null&&(r.distanceKm()==null||r.distanceKm()>f.maxDistanceKm()))continue;
            if(f.minRating()!=null&&(r.rating()==null||r.rating()<f.minRating()))continue;
            Boolean wanted=f.available()!=null?f.available():f.date()!=null?Boolean.TRUE:null;
            if(wanted!=null&&!wanted.equals(r.available()))continue;
            result.add(r);
        }
        String sort=f.sort()==null?"name":f.sort().toLowerCase(Locale.ROOT);
        Comparator<CareServiceResponse> comparator=switch(sort){
            case "price"->Comparator.comparing(CareServiceResponse::price);
            case "pricedesc"->Comparator.comparing(CareServiceResponse::price).reversed();
            case "distance"->Comparator.comparing(r->r.distanceKm()==null?Double.POSITIVE_INFINITY:r.distanceKm());
            case "rating"->Comparator.comparing((CareServiceResponse r)->r.rating()==null?0.0:r.rating()).reversed();
            case "popularity"->Comparator.comparingLong(CareServiceResponse::popularity).reversed();
            default->Comparator.comparing(CareServiceResponse::name);
        };
        result.sort(comparator.thenComparing(CareServiceResponse::id));return result;
    }

    // Kalendoriui grąžinami tik laisvi laikai, be kitų klientų rezervacijų.
    public List<AvailabilityResponse> availability(User user,Integer id,java.time.LocalDate date,Integer employeeId,int stepMinutes) {
        CareService service=require(user,id);
        if(stepMinutes<1||stepMinutes>120)throw new IllegalArgumentException("Time step must be from 1 to 120 minutes.");
        if(employeeId!=null&&service.getEmployees().stream().noneMatch(e->e.getId().equals(employeeId)))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Employee is not assigned to this service.");
        List<AvailabilityResponse> result=new ArrayList<>();
        for(User employee:service.getEmployees()){
            if(employeeId!=null&&!employee.getId().equals(employeeId))continue;
            List<java.time.LocalTime> times=new ArrayList<>();
            Company company=employee instanceof Vet v?v.getCompany():employee instanceof Groomer g?g.getCompany():null;
            if(service.isActive()&&service.getCompany().isActive()&&!employee.isBlocked()
                    &&company!=null&&company.getId().equals(service.getCompany().getId())){
                List<WorkSchedule> schedules=em.createQuery("SELECT w FROM WorkSchedule w WHERE w.employee.id = :employeeId AND w.dayOfWeek = :dayOfWeek",WorkSchedule.class)
                        .setParameter("employeeId",employee.getId()).setParameter("dayOfWeek",date.getDayOfWeek()).getResultList();
                for(WorkSchedule schedule:schedules){
                    java.time.LocalDateTime end=date.atTime(schedule.getEndTime());
                    for(java.time.LocalDateTime start=date.atTime(schedule.getStartTime());start.isBefore(end);start=start.plusMinutes(stepMinutes)){
                        try{
                            RegistrationAvailability.check(em,employee.getId(),date.toString(),start.toLocalTime().toString(),
                                    service.getDurationMinutes(),null,LockModeType.NONE);
                            times.add(start.toLocalTime());
                        }catch(IllegalArgumentException ignored){}
                    }
                }
            }
            result.add(new AvailabilityResponse(employee.getId(),employee.getName(),date,times));
        }
        return result;
    }
    private void validate(ServiceSearch f){
        if(f.minPrice()!=null&&f.minPrice().signum()<0||f.maxPrice()!=null&&f.maxPrice().signum()<0
                ||f.minPrice()!=null&&f.maxPrice()!=null&&f.minPrice().compareTo(f.maxPrice())>0)
            throw new IllegalArgumentException("Invalid price range.");
        if(f.minDurationMinutes()!=null&&f.minDurationMinutes()<=0||f.maxDurationMinutes()!=null&&f.maxDurationMinutes()<=0
                ||f.minDurationMinutes()!=null&&f.maxDurationMinutes()!=null&&f.minDurationMinutes()>f.maxDurationMinutes())
            throw new IllegalArgumentException("Invalid duration range.");
        if((f.latitude()==null)!=(f.longitude()==null))throw new IllegalArgumentException("Provide both coordinates.");
        if(f.latitude()!=null&&(!Double.isFinite(f.latitude())||!Double.isFinite(f.longitude())||Math.abs(f.latitude())>90||Math.abs(f.longitude())>180))
            throw new IllegalArgumentException("Invalid coordinates.");
        if(f.maxDistanceKm()!=null&&(!Double.isFinite(f.maxDistanceKm())||f.maxDistanceKm()<0||f.latitude()==null))
            throw new IllegalArgumentException("Distance filter requires coordinates and a nonnegative radius.");
        if((f.date()==null)!=(f.time()==null)||f.available()!=null&&f.date()==null)
            throw new IllegalArgumentException("Provide date and time for availability filtering.");
        if(f.minRating()!=null&&(!Double.isFinite(f.minRating())||f.minRating()<0||f.minRating()>5))
            throw new IllegalArgumentException("Rating must be between 0 and 5.");
        String sort=f.sort()==null?"name":f.sort().toLowerCase(Locale.ROOT);
        if(!List.of("name","price","pricedesc","distance","rating","popularity").contains(sort)||sort.equals("distance")&&f.latitude()==null)
            throw new IllegalArgumentException("Invalid sort or missing coordinates.");
    }
    public EmployeeProfileResponse getEmployee(User user,Integer id){
        checkUser(user);
        User employee=em.find(User.class,id);
        Company company=employee instanceof Vet v?v.getCompany():employee instanceof Groomer g?g.getCompany():null;
        if(company==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Employee not found.");
        boolean manages=user instanceof Manager&&company.getManager().getId().equals(user.getId());
        if((employee.isBlocked()||!company.isActive())&&!(user instanceof Admin)&&!manages&&!user.getId().equals(id))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Employee not found.");
        String specialization=employee instanceof Vet v?v.getSpecialization():((Groomer)employee).getSpecialization();
        return new EmployeeProfileResponse(employee.getId(),employee.getName(),employee instanceof Vet?"VET":"GROOMER",
                specialization,company.getId(),company.getName(),company.getCity());
    }
    public CareServiceResponse getService(User user,Integer id){return response(user,require(user,id),null,null,null,null);}
    @Transactional public CareServiceResponse location(User user,Integer id,LocationRequest request){
        CareService s=require(user,id);
        if(!(user instanceof Admin)&&!(user instanceof Manager&&s.getCompany().getManager().getId().equals(user.getId())))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Service update denied.");
        em.lock(s,LockModeType.PESSIMISTIC_WRITE);s.setLocation(request.location());
        return response(user,s,null,null,null,null);
    }
    private boolean available(CareService s,java.time.LocalDate date,java.time.LocalTime time){
        if(!s.isActive()||!s.getCompany().isActive())return false;
        for(User employee:s.getEmployees()){
            Company c=employee instanceof Vet v?v.getCompany():employee instanceof Groomer g?g.getCompany():null;
            if(employee.isBlocked()||c==null||!c.getId().equals(s.getCompany().getId()))continue;
            try{
                RegistrationAvailability.check(em,employee.getId(),date.toString(),time.toString(),s.getDurationMinutes(),null,LockModeType.NONE);
                return true;
            }catch(IllegalArgumentException ignored){}
        }
        return false;
    }
    private Double distance(Company c,Double lat,Double lon){
        if(lat==null||c.getLatitude()==null||c.getLongitude()==null)return null;
        double dlat=Math.toRadians(c.getLatitude()-lat),dlon=Math.toRadians(c.getLongitude()-lon);
        double a=Math.pow(Math.sin(dlat/2),2)+Math.cos(Math.toRadians(lat))*Math.cos(Math.toRadians(c.getLatitude()))*Math.pow(Math.sin(dlon/2),2);
        a=Math.min(1,Math.max(0,a));
        return Math.round(6371*2*Math.atan2(Math.sqrt(a),Math.sqrt(Math.max(0,1-a)))*100.0)/100.0;
    }
    private CareServiceResponse response(User user,CareService s,Double lat,Double lon,java.time.LocalDate date,java.time.LocalTime time){
        Company c=s.getCompany();
        Object[] ratings=em.createQuery("SELECT AVG(v.rating), COUNT(v) FROM Review v WHERE v.active = true AND v.targetCompany.id = :id",Object[].class)
                .setParameter("id",c.getId()).getSingleResult();
        if(((Number)ratings[1]).longValue()==0&&!s.getEmployees().isEmpty()){
            ratings=em.createQuery("SELECT AVG(v.rating), COUNT(v) FROM Review v WHERE v.active = true "
                            +"AND v.target = :target AND v.targetUser.id IN :ids",Object[].class)
                    .setParameter("target",ReviewTarget.EMPLOYEE).setParameter("ids",s.getEmployees().stream().map(User::getId).toList()).getSingleResult();
        }
        long popularity=em.createQuery("SELECT COUNT(r) FROM Registration r WHERE r.service.id = :id "
                        +"AND (r.cancelled = false OR r.cancelled IS NULL)",Long.class).setParameter("id",s.getId()).getSingleResult();
        List<EmployeeResponse> employees=s.getEmployees().stream()
                .filter(e->!e.isBlocked()||user instanceof Admin||user instanceof Manager)
                .map(e->new EmployeeResponse(e.getId(),e.getName())).toList();
        return new CareServiceResponse(s.getId(),s.getName(),s.getDescription(),s.getType(),s.getPrice(),s.getDurationMinutes(),s.isActive(),
                c.getId(),c.getName(),c.getCity(),c.getAddress(),List.copyOf(s.getPetTypes()),List.copyOf(s.getPetSizes()),employees,
                s.getLocation(),distance(c,lat,lon),ratings[0]==null?null:((Number)ratings[0]).doubleValue(),((Number)ratings[1]).longValue(),
                popularity,date==null?null:available(s,date,time));
    }
}
