package web.dto;

import models.PetSize;
import models.PetType;
import models.ServiceType;

import java.math.BigDecimal;
import java.util.List;

public class CareServiceDTOs {
    private CareServiceDTOs() {}

    public record EmployeeResponse(Integer id, String name) {}

    public record CareServiceResponse(Integer id, String name, String description, ServiceType type,
            BigDecimal price, int durationMinutes, boolean active, Integer companyId, String companyName,
            String city, String address, List<PetType> petTypes, List<PetSize> petSizes,
            List<EmployeeResponse> employees) {}
}
