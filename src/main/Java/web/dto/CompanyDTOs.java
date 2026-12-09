package web.dto;
import jakarta.validation.constraints.*;
public class CompanyDTOs {
    private CompanyDTOs() {}
    public record CoordinatesRequest(@NotNull @DecimalMin("-90") @DecimalMax("90") Double latitude,
            @NotNull @DecimalMin("-180") @DecimalMax("180") Double longitude) {}
    public record CompanyResponse(Integer id,String name,String city,String address,boolean active,Double latitude,Double longitude) {}
}
