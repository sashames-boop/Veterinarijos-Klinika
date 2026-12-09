package models;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.*;

@Entity
@Table(name = "review", uniqueConstraints = @UniqueConstraint(columnNames = {"registration_id", "author_id"}))
public class Review {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "registration_id", nullable = false)
    private Registration registration;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "author_id", nullable = false)
    private User author;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private ReviewTarget target;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "target_user_id")
    private User targetUser;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "target_company_id")
    private Company targetCompany;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "target_pet_id")
    private Pet targetPet;
    @Column(nullable = false)
    private int rating;

    private Integer petRating;
    @Column(length = 4000)
    private String comment;
    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private boolean active = true;

    public Review() {}
    public Integer getId() { return id; }

    public Registration getRegistration() { return registration; }
    public void setRegistration(Registration registration) { this.registration = registration; }

    public User getAuthor() { return author; }
    public void setAuthor(User author) { this.author = author; }

    public ReviewTarget getTarget() { return target; }
    public void setTarget(ReviewTarget target) { this.target = target; }

    public User getTargetUser() { return targetUser; }
    public void setTargetUser(User targetUser) { this.targetUser = targetUser; }

    public Company getTargetCompany() { return targetCompany; }
    public void setTargetCompany(Company targetCompany) { this.targetCompany = targetCompany; }

    public Pet getTargetPet() { return targetPet; }
    public void setTargetPet(Pet targetPet) { this.targetPet = targetPet; }

    public int getRating() { return rating; }
    public void setRating(int rating) { this.rating = rating; }

    public Integer getPetRating() { return petRating; }
    public void setPetRating(Integer petRating) { this.petRating = petRating; }

    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
