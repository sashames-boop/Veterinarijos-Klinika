package web.dto;
import jakarta.validation.constraints.*;
import models.ReviewTarget;
import java.time.LocalDateTime;

public class ReviewDTOs {
    private ReviewDTOs() {}
    public record ReviewRequest(@NotNull ReviewTarget target, @Min(1) @Max(5) int rating,
            @Min(1) @Max(5) Integer petRating, @Size(max = 4000) String comment) {}
    public record ModerationRequest(@NotNull Boolean active) {}
    public record ReviewResponse(Integer id, Integer registrationId, Integer authorId, String authorName,
            ReviewTarget target, Integer targetUserId, Integer targetCompanyId, Integer targetPetId,
            int rating, Integer petRating, String comment, LocalDateTime createdAt, boolean active) {}
    public record RatingSummary(Double average, long count) {}
    public record BookingRatings(RatingSummary employee, RatingSummary company, RatingSummary client, RatingSummary pet) {}
}
