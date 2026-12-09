package web.dto;
import jakarta.validation.constraints.NotNull;
import models.*;
import org.springframework.format.annotation.DateTimeFormat;
import java.math.BigDecimal;
import java.time.*;
import java.util.List;

public class CareServiceDTOs {
    private CareServiceDTOs() {}
    public record AvailabilityResponse(Integer employeeId,String employeeName,LocalDate date,List<LocalTime> times) {}
    public record EmployeeProfileResponse(Integer id,String name,String type,String specialization,Integer companyId,String companyName,String city) {}
    public record EmployeeResponse(Integer id,String name) {}
    public record LocationRequest(@NotNull ServiceLocation location) {}
    public record ServiceSearch(String name,ServiceType type,BigDecimal minPrice,BigDecimal maxPrice,String city,
            Double latitude,Double longitude,Double maxDistanceKm,
            @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate date,
            @DateTimeFormat(iso=DateTimeFormat.ISO.TIME) LocalTime time,
            PetType petType,PetSize petSize,Integer minDurationMinutes,Integer maxDurationMinutes,
            Double minRating,ServiceLocation location,Boolean available,String sort) {}
    public record CareServiceResponse(Integer id,String name,String description,ServiceType type,
            BigDecimal price,int durationMinutes,boolean active,Integer companyId,String companyName,
            String city,String address,List<PetType> petTypes,List<PetSize> petSizes,List<EmployeeResponse> employees,
            ServiceLocation location,Double distanceKm,Double rating,long reviewCount,long popularity,Boolean available) {}
}
