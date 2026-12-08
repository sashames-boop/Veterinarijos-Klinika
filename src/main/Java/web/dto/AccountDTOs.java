package web.dto;

import jakarta.validation.constraints.*;
import org.hibernate.usertype.UserType;

public class AccountDTOs {

    private AccountDTOs() {}
    public enum AccountType {
        GROOMER, VET, ADMIN, CLIENT, MANAGER
    }

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}

    public record CreateUserRequest(@NotNull AccountType type, @NotBlank @Size(min = 3, max = 50) String name,
            @NotBlank @Pattern(regexp = "\\+[0-9]{11}") String phone, @NotBlank @Size(min = 3, max = 20) String username,
            @NotBlank @Size(min = 6, max = 72) String password, @Email String email, String specialization) {}

    public record CreateClientRequest(@NotBlank @Size(min = 3, max = 50) String name, @NotBlank @Pattern(regexp = "\\+[0-9]{11}") String phone,
            @NotBlank @Size(min = 3, max = 20) String username, @NotBlank @Size(min = 6, max = 72) String password,
            @NotBlank @Email String email) {}

    public record CreateSpecialistRequest(@NotBlank @Size(min = 3, max = 50) String name,
            @NotBlank @Pattern(regexp = "\\+[0-9]{11}") String phone,
            @NotBlank @Size(min = 3, max = 20) String username, @NotBlank @Size(min = 6, max = 72) String password,
            @NotBlank @Size(max = 255) String specialization) {}

    public record CreateAdminRequest(@NotBlank @Size(min = 3, max = 50) String name,
            @NotBlank @Pattern(regexp = "\\+[0-9]{11}") String phone,
            @NotBlank @Size(min = 3, max = 20) String username, @NotBlank @Size(min = 6, max = 72) String password) {}

    public record UpdateAccountRequest(@NotBlank @Size(min = 3, max = 50) String name, @NotBlank @Pattern(regexp = "\\+[0-9]{11}") String phone,
            @NotBlank @Size(min = 3, max = 20) String username, @Email String email, String specialization) {}

    public record AccountResponse(Integer id, String type, String name, String phone, String username, boolean blocked,
            String email, String specialization) {}

    public record UpdateBlockedRequest(@NotNull Boolean blocked) {}
}
