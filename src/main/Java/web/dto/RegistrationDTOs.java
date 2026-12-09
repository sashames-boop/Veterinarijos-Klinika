package web.dto;

import jakarta.validation.constraints.*;
import models.PetSize;
import models.RegistrationStatus;
import models.ServiceType;
import java.time.LocalDateTime;

public class RegistrationDTOs {

    private RegistrationDTOs() {}

    public record CreateRegistrationRequest(@NotNull @Positive Integer petId,
            @NotNull @Positive Integer specialistId,
            @NotNull @Positive Integer serviceId, @NotNull PetSize petSize,
            @NotBlank @Pattern(regexp = "[0-9]{4}-[0-9]{2}-[0-9]{2}") String date,
            @NotBlank @Pattern(regexp = "([01][0-9]|2[0-3]):[0-5][0-9](:[0-5][0-9])?") String time) {}

    public record UpdateRegistrationRequest(
            @NotBlank @Pattern(regexp = "[0-9]{4}-[0-9]{2}-[0-9]{2}") String date,
            @NotBlank @Pattern(regexp = "([01][0-9]|2[0-3]):[0-5][0-9](:[0-5][0-9])?") String time) {}

    public record RegistrationResponse(Integer id, String date, String time,
            Integer clientId, String clientName, Integer petId, String petName,
            Integer specialistId, String specialistName, String specialistType, boolean confirmed, boolean cancelled,
            Integer serviceId, String serviceName, PetSize petSize, RegistrationStatus status,
            LocalDateTime startedAt, LocalDateTime finishedAt, String actions, Double distanceKm, Boolean fed, ServiceType serviceType) {}
}
