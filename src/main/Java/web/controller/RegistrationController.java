package web.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import web.dto.RegistrationDTOs.*;
import web.service.RegistrationService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
public class RegistrationController {
    private final RegistrationService service;

    public RegistrationController(RegistrationService service) {
        this.service = service;
    }

    @GetMapping("/registrations")
    public List<RegistrationResponse> getRegistrations(@RequestParam(name = "name", defaultValue = "") String name,
            @RequestParam(name = "clientId", required = false) Integer clientId,
            @RequestParam(name = "specialistId", required = false) Integer specialistId) {
        return service.getRegistrations(name, clientId, specialistId);
    }
    @GetMapping("/registrations/{id}")
    public RegistrationResponse getRegistration(@PathVariable("id") Integer id) {
        return service.getRegistration(id);
    }
    @PostMapping("/registrations")
    public ResponseEntity<RegistrationResponse> createRegistration(@Valid @RequestBody CreateRegistrationRequest request) {
        RegistrationResponse response = service.createRegistration(request);
        return ResponseEntity.created(URI.create("/api/registrations/" + response.id())).body(response);
    }
    @PutMapping("/registrations/{id}")
    public RegistrationResponse updateRegistration(@PathVariable("id") Integer id,
                                                   @Valid @RequestBody UpdateRegistrationRequest request) {
        return service.updateRegistration(id, request);
    }
    @DeleteMapping("/registrations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRegistration(@PathVariable("id") Integer id) {
        service.deleteRegistration(id);
    }

    @PostMapping("/registrations/{id}/confirm")
    public RegistrationResponse confirmRegistration(@PathVariable("id") Integer id) {
        return service.confirmRegistration(id);
    }
    @PostMapping("/registrations/{id}/cancel")
    public RegistrationResponse cancelRegistration(@PathVariable("id") Integer id) {
        return service.cancelRegistration(id);
    }
    @GetMapping("/clients/{id}/registrations")
    public List<RegistrationResponse> getClientRegistrations(@PathVariable("id") Integer id) {
        return service.getClientRegistrations(id);
    }
    @GetMapping("/pets/{id}/registrations")
    public List<RegistrationResponse> getPetRegistrations(@PathVariable("id") Integer id) {
        return service.getPetRegistrations(id);
    }
    @GetMapping("/vets/{id}/registrations")
    public List<RegistrationResponse> getVetRegistrations(@PathVariable("id") Integer id) {
        return service.getVetRegistrations(id);
    }
    @GetMapping("/groomers/{id}/registrations")
    public List<RegistrationResponse> getGroomerRegistrations(@PathVariable("id") Integer id) {
        return service.getGroomerRegistrations(id);
    }
}
