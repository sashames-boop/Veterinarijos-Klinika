package web.dto;
import jakarta.validation.constraints.*;
import models.*;
import java.time.LocalDateTime;

public class ExecutionDTOs {
    private ExecutionDTOs() {}
    public record ExecutionRequest(@Size(max = 4000) String actions, @DecimalMin("0.0") Double distanceKm, Boolean fed) {}
    public record ExecutionResponse(Integer registrationId, RegistrationStatus status, LocalDateTime startedAt,
            LocalDateTime finishedAt, String actions, Double distanceKm, Boolean fed) {}
    public record IncidentRequest(@NotBlank @Size(max = 4000) String comment) {}
    public record IncidentEntry(int id, Integer registrationId, String comment, IncidentStatus status,
            LocalDateTime createdAt, LocalDateTime modifiedAt) {}
    public record PhotoResponse(Integer id, Integer registrationId, Integer uploadedById, String uploadedByName,
            String url, LocalDateTime createdAt) {}
}
