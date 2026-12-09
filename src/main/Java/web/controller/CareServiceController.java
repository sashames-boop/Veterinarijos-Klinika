package web.controller;
import jakarta.validation.Valid;
import models.User;
import org.springframework.web.bind.annotation.*;
import web.dto.CareServiceDTOs.*;
import web.service.CareServiceService;
import java.util.List;

@RestController
@RequestMapping("/api")
public class CareServiceController {
    private final CareServiceService service;
    public CareServiceController(CareServiceService service){this.service=service;}
    @GetMapping("/services")
    public List<CareServiceResponse> getServices(@RequestAttribute("currentUser") User user,@ModelAttribute ServiceSearch search){
        return service.getServices(user,search);
    }
    @GetMapping("/employees/{id}")
    public EmployeeProfileResponse getEmployee(@RequestAttribute("currentUser") User user,@PathVariable Integer id){return service.getEmployee(user,id);}
    @GetMapping("/services/{id}")
    public CareServiceResponse getService(@RequestAttribute("currentUser") User user,@PathVariable Integer id){return service.getService(user,id);}

    @GetMapping("/services/{id}/availability")
    public List<AvailabilityResponse> availability(@RequestAttribute("currentUser") User user,@PathVariable Integer id,
            @RequestParam @org.springframework.format.annotation.DateTimeFormat(iso=org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate date,
            @RequestParam(required=false) Integer employeeId,@RequestParam(defaultValue="30") int stepMinutes){
        return service.availability(user,id,date,employeeId,stepMinutes);
    }
    @PatchMapping("/services/{id}/location")
    public CareServiceResponse location(@RequestAttribute("currentUser") User user,@PathVariable Integer id,
            @Valid @RequestBody LocationRequest request){return service.location(user,id,request);}
}
