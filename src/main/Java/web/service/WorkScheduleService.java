package web.service;
import hibernate.WorkScheduleValidation;
import jakarta.persistence.*;
import models.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import web.dto.WorkScheduleDTOs.*;
import java.util.*;

@Service
@Transactional(readOnly = true)
public class WorkScheduleService {
    @PersistenceContext private EntityManager em;

    private User employee(User user, Integer id, LockModeType lock) {
        if (user == null || user.isBlocked()) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Schedule access denied.");
        User employee = em.find(User.class, id, lock);
        Company company = employee instanceof Vet v ? v.getCompany() : employee instanceof Groomer g ? g.getCompany() : null;
        if (!(employee instanceof Vet || employee instanceof Groomer)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Employee not found.");
        }
        boolean allowed = user instanceof Admin || (user instanceof Vet || user instanceof Groomer) && user.getId().equals(id)
                || user instanceof Manager && company != null && company.getManager().getId().equals(user.getId());
        if (!allowed) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Schedule access denied.");
        return employee;
    }
    public List<ScheduleResponse> list(User user, Integer employeeId) {
        employee(user, employeeId, LockModeType.NONE);
        return em.createQuery("SELECT w FROM WorkSchedule w WHERE w.employee.id = :id", WorkSchedule.class)
                .setParameter("id", employeeId).getResultList().stream()
                .sorted(Comparator.comparing(WorkSchedule::getDayOfWeek)).map(this::response).toList();
    }
    public ScheduleResponse get(User user,Integer employeeId,Integer id) {
        employee(user,employeeId,LockModeType.NONE);
        WorkSchedule w=em.find(WorkSchedule.class,id);
        if(w==null||!w.getEmployee().getId().equals(employeeId))
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Schedule not found.");
        return response(w);
    }
    @Transactional
    public ScheduleResponse save(User user, Integer employeeId, Integer id, ScheduleRequest request) {
        WorkScheduleValidation.validate(request.dayOfWeek(), request.startTime(), request.endTime(),
                request.breakStart(), request.breakEnd(), request.capacity());
        User employee = employee(user, employeeId, LockModeType.PESSIMISTIC_WRITE);
        WorkSchedule schedule = id == null ? new WorkSchedule() : em.find(WorkSchedule.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (schedule == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Schedule not found.");
        if (id != null && !schedule.getEmployee().getId().equals(employeeId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Schedule belongs to another employee.");
        }
        long count = em.createQuery("SELECT COUNT(w) FROM WorkSchedule w WHERE w.employee.id = :employee "
                        + "AND w.dayOfWeek = :day AND (:id IS NULL OR w.id <> :id)", Long.class)
                .setParameter("employee", employeeId).setParameter("day", request.dayOfWeek()).setParameter("id", id).getSingleResult();
        if (count > 0) throw new IllegalArgumentException("Schedule for this day already exists.");
        schedule.setEmployee(employee); schedule.setDayOfWeek(request.dayOfWeek());
        schedule.setStartTime(request.startTime()); schedule.setEndTime(request.endTime());
        schedule.setBreakStart(request.breakStart()); schedule.setBreakEnd(request.breakEnd()); schedule.setCapacity(request.capacity());
        if (id == null) em.persist(schedule);
        em.flush();
        return response(schedule);
    }
    @Transactional
    public void delete(User user, Integer employeeId, Integer id) {
        employee(user, employeeId, LockModeType.PESSIMISTIC_WRITE);
        WorkSchedule schedule = em.find(WorkSchedule.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (schedule == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Schedule not found.");
        if (!schedule.getEmployee().getId().equals(employeeId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Schedule access denied.");
        em.remove(schedule);
    }
    private ScheduleResponse response(WorkSchedule w) {
        return new ScheduleResponse(w.getId(), w.getEmployee().getId(), w.getDayOfWeek(), w.getStartTime(),
                w.getEndTime(), w.getBreakStart(), w.getBreakEnd(), w.getCapacity());
    }
}
