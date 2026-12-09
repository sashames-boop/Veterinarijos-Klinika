package models;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;

@Entity
@Table(name = "registration_message")
public class RegistrationMessage {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "registration_id", nullable = false)
    private Registration registration;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "sender_id", nullable = false)
    private User sender;
    @Column(length = 4000, nullable = false)
    private String text;
    @Column(nullable = false)
    private LocalDateTime sentAt = LocalDateTime.now();

    private LocalDateTime editedAt;

    private boolean deleted = false;
    @ElementCollection @CollectionTable(name = "message_reads", joinColumns = @JoinColumn(name = "message_id"))
    @MapKeyColumn(name = "reader_id") @Column(name = "read_at", nullable = false)
    private Map<Integer, LocalDateTime> readAt = new HashMap<>();

    public RegistrationMessage() {}
    public Integer getId() { return id; }

    public Registration getRegistration() { return registration; }
    public void setRegistration(Registration registration) { this.registration = registration; }

    public User getSender() { return sender; }
    public void setSender(User sender) { this.sender = sender; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public LocalDateTime getSentAt() { return sentAt; }
    public void setSentAt(LocalDateTime sentAt) { this.sentAt = sentAt; }

    public LocalDateTime getEditedAt() { return editedAt; }
    public void setEditedAt(LocalDateTime editedAt) { this.editedAt = editedAt; }

    public boolean isDeleted() { return deleted; }
    public void setDeleted(boolean deleted) { this.deleted = deleted; }

    public Map<Integer, LocalDateTime> getReadAt() { return readAt; }
    public void setReadAt(Map<Integer, LocalDateTime> readAt) { this.readAt = readAt; }
}
