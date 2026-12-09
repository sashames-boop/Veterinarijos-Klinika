package web.service;
import jakarta.persistence.*;
import models.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import web.dto.ReviewDTOs.*;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ReviewService {
    @PersistenceContext private EntityManager em;
    private final BookingAccess access;
    public ReviewService(BookingAccess access){this.access=access;}
    public ReviewResponse get(User user,Integer id) {
        access.checkUser(user);
        Review r=em.find(Review.class,id);
        if(r==null||!r.isActive()&&!(user instanceof Admin)&&!r.getAuthor().getId().equals(user.getId()))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Review not found.");
        if(r.getTarget()==ReviewTarget.CLIENT)access.read(user,r.getRegistration().getId(),LockModeType.NONE);
        return response(r);
    }
    @Transactional public ReviewResponse create(User user,Integer id,ReviewRequest request) {
        Registration r=access.read(user,id,LockModeType.PESSIMISTIC_WRITE);
        if(r.getStatus()!=RegistrationStatus.COMPLETED)throw new IllegalStateException("Complete the registration before reviewing.");
        long count=em.createQuery("SELECT COUNT(v) FROM Review v WHERE v.registration.id = :id AND v.author.id = :author",Long.class)
                .setParameter("id",id).setParameter("author",user.getId()).getSingleResult();
        if(count>0)throw new IllegalStateException("You already reviewed this registration.");
        Review review=new Review();review.setRegistration(r);review.setAuthor(em.getReference(User.class,user.getId()));
        review.setTarget(request.target());
        if(user instanceof Client&&r.getClient()!=null&&user.getId().equals(r.getClient().getId())) {
            if(request.petRating()!=null)throw new IllegalArgumentException("Only the worker rates pet behaviour.");
            if(request.target()==ReviewTarget.EMPLOYEE) {
                if(access.worker(r)==null)throw new IllegalArgumentException("Registration has no worker.");
                review.setTargetUser(access.worker(r));
            } else if(request.target()==ReviewTarget.COMPANY) {
                if(access.company(r)==null)throw new IllegalArgumentException("Registration has no company.");
                review.setTargetCompany(access.company(r));
            } else throw new IllegalArgumentException("Client can review the worker or company.");
        } else if((user instanceof Vet||user instanceof Groomer)&&access.worker(r)!=null
                &&user.getId().equals(access.worker(r).getId())) {
            if(request.target()!=ReviewTarget.CLIENT||request.petRating()==null)
                throw new IllegalArgumentException("Worker must rate the client and pet behaviour.");
            review.setTargetUser(r.getClient());review.setTargetPet(r.getPet());
        } else throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Only the client and assigned worker can review.");
        apply(review,request);em.persist(review);em.flush();return response(review);
    }
    private void apply(Review review,ReviewRequest request) {
        if(request.rating()<1||request.rating()>5||request.petRating()!=null&&(request.petRating()<1||request.petRating()>5))
            throw new IllegalArgumentException("Ratings must be from 1 to 5.");
        review.setRating(request.rating());review.setPetRating(request.petRating());
        review.setComment(request.comment()==null?null:request.comment().trim());
    }
    public List<ReviewResponse> booking(User user,Integer id) {
        access.read(user,id,LockModeType.NONE);
        return em.createQuery("SELECT v FROM Review v WHERE v.registration.id = :id ORDER BY v.createdAt, v.id",Review.class)
                .setParameter("id",id).getResultList().stream().filter(v->v.isActive()||user instanceof Admin||v.getAuthor().getId().equals(user.getId()))
                .map(this::response).toList();
    }
    private void provider(User user,Integer id,boolean company) {
        access.checkUser(user);
        if(company) {
            if(em.find(Company.class,id)==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Company not found.");
        } else {
            User target=em.find(User.class,id);
            if(!(target instanceof Vet||target instanceof Groomer))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Employee not found.");
        }
    }
    public List<ReviewResponse> providerReviews(User user,Integer id,boolean company) {
        provider(user,id,company);
        String condition=company?"v.targetCompany.id = :id":"v.targetUser.id = :id AND v.target = :target";
        var query=em.createQuery("SELECT v FROM Review v WHERE v.active = true AND "+condition+" ORDER BY v.createdAt DESC, v.id DESC",Review.class)
                .setParameter("id",id);
        if(!company)query.setParameter("target",ReviewTarget.EMPLOYEE);
        return query.getResultList().stream().map(this::response).toList();
    }
    public RatingSummary providerRating(User user,Integer id,boolean company) {
        provider(user,id,company);
        return average(id,company?"targetCompany":"targetUser",false);
    }
    private RatingSummary average(Integer id,String field,boolean pet) {
        if(id==null)return new RatingSummary(null,0);
        String rating=pet?"v.petRating":"v.rating";
        Object[] values=em.createQuery("SELECT AVG("+rating+"), COUNT("+rating+") FROM Review v WHERE v.active = true AND v."+field+".id = :id",Object[].class)
                .setParameter("id",id).getSingleResult();
        return new RatingSummary(values[0]==null?null:((Number)values[0]).doubleValue(),((Number)values[1]).longValue());
    }
    public BookingRatings bookingRatings(User user,Integer id) {
        Registration r=access.read(user,id,LockModeType.NONE);
        return new BookingRatings(average(access.worker(r)==null?null:access.worker(r).getId(),"targetUser",false),
                average(access.company(r)==null?null:access.company(r).getId(),"targetCompany",false),
                average(r.getClient()==null?null:r.getClient().getId(),"targetUser",false),
                average(r.getPet()==null?null:r.getPet().getId(),"targetPet",true));
    }
    private Review require(User user,Integer id) {
        access.checkUser(user);
        Review r=em.find(Review.class,id,LockModeType.PESSIMISTIC_WRITE);
        if(r==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Review not found.");
        return r;
    }
    @Transactional public ReviewResponse edit(User user,Integer id,ReviewRequest request) {
        Review r=require(user,id);
        if(!r.getAuthor().getId().equals(user.getId()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Only the author can edit.");
        if(!r.isActive())throw new IllegalStateException("Review is inactive.");
        if(request.target()!=r.getTarget()||(r.getTarget()==ReviewTarget.CLIENT)!=(request.petRating()!=null))
            throw new IllegalArgumentException("Review target cannot change.");
        apply(r,request);return response(r);
    }
    @Transactional public void delete(User user,Integer id) {
        Review r=require(user,id);
        if(!(user instanceof Admin)&&!r.getAuthor().getId().equals(user.getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Review deletion denied.");
        r.setActive(false);
    }
    @Transactional public ReviewResponse moderate(User user,Integer id,boolean active) {
        if(!(user instanceof Admin))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Admin access required.");
        Review r=require(user,id);r.setActive(active);return response(r);
    }
    private ReviewResponse response(Review r) {
        return new ReviewResponse(r.getId(),r.getRegistration().getId(),r.getAuthor().getId(),r.getAuthor().getName(),r.getTarget(),
                r.getTargetUser()==null?null:r.getTargetUser().getId(),r.getTargetCompany()==null?null:r.getTargetCompany().getId(),
                r.getTargetPet()==null?null:r.getTargetPet().getId(),r.getRating(),r.getPetRating(),r.getComment(),r.getCreatedAt(),r.isActive());
    }
}
