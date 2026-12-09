package web.service;
import jakarta.persistence.*;
import models.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import web.dto.CommentDTOs.*;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class CommentService {
    @PersistenceContext private EntityManager em;
    private final BookingAccess access;
    public CommentService(BookingAccess access){this.access=access;}
    private void target(Integer company,Integer employee) {
        if((company==null)==(employee==null))throw new IllegalArgumentException("Choose exactly one company or employee profile.");
        if(company!=null&&em.find(Company.class,company)==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Company not found.");
        if(employee!=null){
            User u=em.find(User.class,employee);
            if(!(u instanceof Vet||u instanceof Groomer))throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Employee not found.");
        }
    }
    public List<CommentResponse> list(User user,Integer company,Integer employee) {
        access.checkUser(user);target(company,employee);
        return em.createQuery("SELECT c FROM ProfileComment c WHERE c."+(company!=null?"company":"employee")
                        +".id = :id ORDER BY c.createdAt, c.id",ProfileComment.class)
                .setParameter("id",company!=null?company:employee).getResultList().stream().map(this::response).toList();
    }
    public CommentResponse get(User user,Integer id) {
        access.checkUser(user);
        ProfileComment c=em.find(ProfileComment.class,id);
        if(c==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Comment not found.");
        return response(c);
    }
    @Transactional public CommentResponse create(User user,CommentRequest request) {
        access.checkUser(user);
        ProfileComment parent=null;
        Integer company=request.companyId(),employee=request.employeeId();
        if(request.parentId()!=null){
            parent=em.find(ProfileComment.class,request.parentId());
            if(parent==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Parent comment not found.");
            Integer pc=parent.getCompany()==null?null:parent.getCompany().getId();
            Integer pe=parent.getEmployee()==null?null:parent.getEmployee().getId();
            if(company!=null&&!company.equals(pc)||employee!=null&&!employee.equals(pe))
                throw new IllegalArgumentException("Reply must belong to the same profile.");
            company=pc;employee=pe;
        }
        target(company,employee);
        ProfileComment c=new ProfileComment();
        c.setAuthor(em.getReference(User.class,user.getId()));c.setParent(parent);c.setText(request.text().trim());
        if(company!=null)c.setCompany(em.getReference(Company.class,company));
        if(employee!=null)c.setEmployee(em.getReference(User.class,employee));
        em.persist(c);em.flush();return response(c);
    }
    private ProfileComment require(User user,Integer id) {
        access.checkUser(user);ProfileComment c=em.find(ProfileComment.class,id,LockModeType.PESSIMISTIC_WRITE);
        if(c==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Comment not found.");return c;
    }
    @Transactional public CommentResponse edit(User user,Integer id,EditCommentRequest request) {
        ProfileComment c=require(user,id);
        if(!c.getAuthor().getId().equals(user.getId()))throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Only the author can edit.");
        if(c.isDeleted())throw new IllegalStateException("Comment is deleted.");
        c.setText(request.text().trim());c.setEditedAt(LocalDateTime.now());return response(c);
    }
    @Transactional public void delete(User user,Integer id) {
        ProfileComment c=require(user,id);
        if(!(user instanceof Admin)&&!c.getAuthor().getId().equals(user.getId()))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Comment deletion denied.");
        c.setDeleted(true);c.setText("");c.setEditedAt(LocalDateTime.now());
    }
    private CommentResponse response(ProfileComment c) {
        return new CommentResponse(c.getId(),c.getCompany()==null?null:c.getCompany().getId(),
                c.getEmployee()==null?null:c.getEmployee().getId(),c.getParent()==null?null:c.getParent().getId(),
                c.getAuthor().getId(),c.getAuthor().getName(),c.isDeleted()?null:c.getText(),c.getCreatedAt(),c.getEditedAt(),c.isDeleted());
    }
}
