package web.dto;

import jakarta.validation.constraints.*;
import models.IncidentStatus;

import java.time.LocalDateTime;

public class IncidentDTOs {

    private IncidentDTOs() {}

    public record CreateIncidentRequest(@NotBlank @Size(max = 255) String comment, @NotNull IncidentStatus status) {}

    public record UpdateIncidentRequest(@NotBlank @Size(max = 255) String comment, @NotNull IncidentStatus status) {}

    public record IncidentResponse(Integer id, String comment, IncidentStatus status,
            LocalDateTime registrationDate, LocalDateTime modificationDate) {}
}
