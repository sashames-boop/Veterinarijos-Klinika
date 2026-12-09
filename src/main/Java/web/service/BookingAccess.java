package web.service;
import jakarta.persistence.*;
import models.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class BookingAccess {
    @PersistenceContext private EntityManager em;
    public void checkUser(User user) {
        if (user == null || user.isBlocked() || !(user instanceof Admin || user instanceof Manager
                || user instanceof Client || user instanceof Vet || user instanceof Groomer)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Access denied.");
        }
    }
    public User worker(Registration r) { return r.getVet() != null ? r.getVet() : r.getGroomer(); }

    public Company company(Registration r) {
        if (r.getService() != null) return r.getService().getCompany();
        return r.getVet() != null ? r.getVet().getCompany() : r.getGroomer() != null ? r.getGroomer().getCompany() : null;
    }

    public boolean participant(User user, Registration r) {
        User worker = worker(r);
        Company company = company(r);
        return user instanceof Client && r.getClient() != null && user.getId().equals(r.getClient().getId())
                || (user instanceof Vet || user instanceof Groomer) && worker != null && user.getId().equals(worker.getId())
                || user instanceof Manager && company != null && user.getId().equals(company.getManager().getId());
    }
    public Registration read(User user, Integer id, LockModeType lock) {
        checkUser(user);
        Registration r = em.find(Registration.class, id, lock);
        if (r == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Registration not found.");
        if (!(user instanceof Admin) && !participant(user, r)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Registration access denied.");
        return r;
    }
    public void requireWorker(User user, Registration r) {
        checkUser(user);
        User worker = worker(r);
        if (!(user instanceof Admin) && !((user instanceof Vet || user instanceof Groomer)
                && worker != null && user.getId().equals(worker.getId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the assigned worker can execute this service.");
        }
    }
}
