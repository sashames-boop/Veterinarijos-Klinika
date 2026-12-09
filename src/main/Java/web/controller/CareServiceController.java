package web.controller;

import models.User;
import org.springframework.web.bind.annotation.*;
import web.dto.CareServiceDTOs.CareServiceResponse;
import web.service.CareServiceService;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CareServiceController {
    private final CareServiceService service;

    public CareServiceController(CareServiceService service) {
        this.service = service;
    }

    @GetMapping("/services")
    public List<CareServiceResponse> getServices(@RequestAttribute("currentUser") User user,
                                               @RequestParam(name = "name", defaultValue = "") String name) {
        return service.getServices(user, name);
    }

    @GetMapping("/services/{id}")
    public CareServiceResponse getService(@RequestAttribute("currentUser") User user, @PathVariable("id") Integer id) {
        return service.getService(user, id);
    }
}
