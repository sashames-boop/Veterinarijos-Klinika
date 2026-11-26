package web.controller;

import jakarta.validation.Valid;
import models.PetType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import web.dto.PetDTOs.*;
import web.service.PetService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
public class PetController {
    private final PetService service;

    public PetController(PetService service) {
        this.service = service;
    }

    @GetMapping("/pets")
    public List<PetResponse> getPets(@RequestParam(name = "name", defaultValue = "") String name,
                                   @RequestParam(name = "ownerId", required = false) Integer ownerId) {
        return service.getPets(name, ownerId);
    }
    @GetMapping("/pets/{id}")
    public PetResponse getPet(@PathVariable("id") Integer id) {
        return service.getPet(id);
    }
    @PostMapping("/pets")
    public ResponseEntity<PetResponse> createPet(@Valid @RequestBody CreatePetRequest request) {
        PetResponse response = service.createPet(request);
        return ResponseEntity.created(URI.create("/api/pets/" + response.id())).body(response);
    }
    @PutMapping("/pets/{id}")
    public PetResponse updatePet(@PathVariable("id") Integer id, @Valid @RequestBody UpdatePetRequest request) {
        return service.updatePet(id, request);
    }
    @DeleteMapping("/pets/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePet(@PathVariable("id") Integer id) {
        service.deletePet(id);
    }

    @PutMapping("/pets/{id}/owner")
    public PetResponse assignOwner(@PathVariable("id") Integer id, @Valid @RequestBody AssignOwnerRequest request) {
        return service.assignOwner(id, request);
    }
    @GetMapping("/clients/{id}/pets")
    public List<PetResponse> getClientPets(@PathVariable("id") Integer id) {
        return service.getClientPets(id);
    }
    @GetMapping("/pet-types")
    public List<PetType> getPetTypes() {
        return List.of(PetType.values());
    }
}
