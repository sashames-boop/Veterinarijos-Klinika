package web.controller;

import jakarta.validation.Valid;
import models.User;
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
    public List<RegistrationResponse> getRegistrations(@RequestAttribute("currentUser") User user, @RequestParam(name = "name", defaultValue = "") String name,
            @RequestParam(name = "clientId", required = false) Integer clientId, @RequestParam(name = "specialistId", required = false) Integer specialistId) {
        return service.getRegistrations(user, name, clientId, specialistId);
    }
    @GetMapping("/registrations/{id}")
    public RegistrationResponse getRegistration(@RequestAttribute("currentUser") User user, @PathVariable("id") Integer id) {
        return service.getRegistration(user, id);
    }
    @PostMapping("/registrations")
    public ResponseEntity<RegistrationResponse> createRegistration(@RequestAttribute("currentUser") User user, @Valid @RequestBody CreateRegistrationRequest request) {
        RegistrationResponse response = service.createRegistration(user, request);
        return ResponseEntity.created(URI.create("/api/registrations/" + response.id())).body(response);
    }
    @PutMapping("/registrations/{id}")
    public RegistrationResponse updateRegistration(@RequestAttribute("currentUser") User user, @PathVariable("id") Integer id,
                                                   @Valid @RequestBody UpdateRegistrationRequest request) {
        return service.updateRegistration(user, id, request);
    }
    @DeleteMapping("/registrations/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRegistration(@PathVariable("id") Integer id) {
        service.deleteRegistration(id);
    }

    @PostMapping("/registrations/{id}/confirm")
    public RegistrationResponse confirmRegistration(@RequestAttribute("currentUser") User user, @PathVariable("id") Integer id) {
        return service.confirmRegistration(user, id);
    }
    @PostMapping("/registrations/{id}/cancel")
    public RegistrationResponse cancelRegistration(@RequestAttribute("currentUser") User user, @PathVariable("id") Integer id) {
        return service.cancelRegistration(user, id);
    }
    @GetMapping("/clients/{id}/registrations")
    public List<RegistrationResponse> getClientRegistrations(@RequestAttribute("currentUser") User user, @PathVariable("id") Integer id) {
        return service.getClientRegistrations(user, id);
    }
    @GetMapping("/pets/{id}/registrations")
    public List<RegistrationResponse> getPetRegistrations(@RequestAttribute("currentUser") User user, @PathVariable("id") Integer id) {
        return service.getPetRegistrations(user, id);
    }
    @GetMapping("/vets/{id}/registrations")
    public List<RegistrationResponse> getVetRegistrations(@RequestAttribute("currentUser") User user, @PathVariable("id") Integer id) {
        return service.getVetRegistrations(user, id);
    }
    @GetMapping("/groomers/{id}/registrations")
    public List<RegistrationResponse> getGroomerRegistrations(@RequestAttribute("currentUser") User user, @PathVariable("id") Integer id) {
        return service.getGroomerRegistrations(user, id);
    }
}
