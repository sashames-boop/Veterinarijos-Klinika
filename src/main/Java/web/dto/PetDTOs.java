package web.dto;

import jakarta.validation.constraints.*;
import models.PetType;

public class PetDTOs {

    private PetDTOs() {}

    public record CreatePetRequest(@NotBlank @Size(max = 255) String name, @NotNull PetType type,
            @NotNull @Min(0) Integer age, @NotNull @Positive Double weight, @Positive Integer ownerId) {}

    public record UpdatePetRequest(@NotBlank @Size(max = 255) String name, @NotNull PetType type,
            @NotNull @Min(0) Integer age, @NotNull @Positive Double weight) {}

    public record AssignOwnerRequest(@NotNull @Positive Integer ownerId) {}

    public record PetResponse(Integer id, String name, PetType type, int age, double weight,
            Integer ownerId, String ownerName) {}
}
