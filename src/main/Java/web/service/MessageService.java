package web.service;
import jakarta.persistence.*;
import models.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import web.dto.MessageDTOs.*;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class MessageService {
    @PersistenceContext private EntityManager em;
    private final BookingAccess access;
    public MessageService(BookingAccess access) { this.access = access; }

    private List<RegistrationMessage> messages(Integer id) {
        return em.createQuery("SELECT m FROM RegistrationMessage m WHERE m.registration.id = :id ORDER BY m.sentAt, m.id",
                RegistrationMessage.class).setParameter("id", id).getResultList();
    }
    public List<MessageResponse> list(User user, Integer id) {
        access.read(user, id, LockModeType.NONE);
        return messages(id).stream().map(m -> response(user, m)).toList();
    }
    public MessageResponse get(User user,Integer id) {
        RegistrationMessage message=em.find(RegistrationMessage.class,id);
        if(message==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Message not found.");
        access.read(user,message.getRegistration().getId(),LockModeType.NONE);
        return response(user,message);
    }
    public long unread(User user, Integer id) {
        access.read(user, id, LockModeType.NONE);
        return messages(id).stream().filter(m -> response(user, m).unread()).count();
    }
    @Transactional
    public MessageResponse send(User user, Integer id, MessageRequest request) {
        Registration r = access.read(user, id, LockModeType.PESSIMISTIC_READ);
        if (!access.participant(user, r)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only participants can send messages.");
        RegistrationMessage m = new RegistrationMessage();
        m.setRegistration(r); m.setSender(em.getReference(User.class, user.getId())); m.setText(request.text().trim());
        m.getReadAt().put(user.getId(), m.getSentAt());
        em.persist(m); em.flush();
        return response(user, m);
    }
    private RegistrationMessage require(User user, Integer id) {
        RegistrationMessage m = em.find(RegistrationMessage.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (m == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Message not found.");
        access.read(user, m.getRegistration().getId(), LockModeType.NONE);
        return m;
    }
    @Transactional
    public MessageResponse edit(User user, Integer id, MessageRequest request) {
        RegistrationMessage m = require(user, id);
        if (m.isDeleted()) throw new IllegalStateException("Message is deleted.");
        if (!m.getSender().getId().equals(user.getId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only the sender can edit a message.");
        m.setText(request.text().trim()); m.setEditedAt(LocalDateTime.now());
        m.getReadAt().clear(); m.getReadAt().put(user.getId(), m.getEditedAt());
        return response(user, m);
    }
    @Transactional
    public void delete(User user, Integer id) {
        RegistrationMessage m = require(user, id);
        if (!(user instanceof Admin) && !m.getSender().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Message deletion denied.");
        }
        m.setDeleted(true); m.setText(""); m.setEditedAt(LocalDateTime.now());
    }
    @Transactional
    public long markRead(User user, Integer id) {
        Registration r = access.read(user, id, LockModeType.PESSIMISTIC_READ);
        if (!access.participant(user, r)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only participants can mark messages read.");
        long count = 0;
        for (RegistrationMessage m : messages(id)) {
            em.refresh(m,LockModeType.PESSIMISTIC_WRITE);
            if (!m.isDeleted() && !m.getReadAt().containsKey(user.getId())) {
                m.getReadAt().put(user.getId(), LocalDateTime.now()); count++;
            }
        }
        return count;
    }
    private MessageResponse response(User user, RegistrationMessage m) {
        LocalDateTime readAt = m.getReadAt().get(user.getId());
        boolean unread = !(user instanceof Admin) && !m.isDeleted() && !m.getSender().getId().equals(user.getId()) && readAt == null;
        return new MessageResponse(m.getId(), m.getRegistration().getId(), m.getSender().getId(), m.getSender().getName(),
                m.isDeleted() ? null : m.getText(), m.getSentAt(), m.getEditedAt(), readAt, unread, m.isDeleted(), java.util.Map.copyOf(m.getReadAt()));
    }
}
