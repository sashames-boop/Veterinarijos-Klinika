package web.service;

import models.Client;
import models.Pet;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import web.dto.PetDTOs.*;
import web.repository.ClientRepository;
import web.repository.PetRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class PetService {
    private final PetRepository pets;
    private final ClientRepository clients;

    public PetService(PetRepository pets, ClientRepository clients) {
        this.pets = pets;
        this.clients = clients;
    }

    public List<PetResponse> getPets(String name, Integer ownerId) {
        List<Pet> result = name == null || name.isBlank() ? pets.findAll() : pets.findByNameContainingIgnoreCase(name);
        return result.stream()
                .filter(pet -> ownerId == null || pet.getOwner() != null && ownerId.equals(pet.getOwner().getId()))
                .map(this::toResponse).toList();
    }

    public List<PetResponse> getClientPets(Integer id) {
        Client client = requireClient(id);
        return client.getPets().stream().map(this::toResponse).toList();
    }

    public PetResponse getPet(Integer id) { return toResponse(requirePet(id)); }

    //CREATE PET ----------------------------------------------------------------------------------------------------
    @Transactional
    public PetResponse createPet(CreatePetRequest request) {
        Pet pet = new Pet();
        apply(pet, new UpdatePetRequest(request.name(), request.type(), request.age(), request.weight()));
        if (request.ownerId() != null) {
            requireClient(request.ownerId()).registerPet(pet);
        }
        return toResponse(pets.saveAndFlush(pet));
    }

    //UPDATE PET ----------------------------------------------------------------------------------------------------
    @Transactional
    public PetResponse updatePet(Integer id, UpdatePetRequest request) {
        Pet pet = requirePet(id);
        apply(pet, request);
        return toResponse(pets.saveAndFlush(pet));
    }

    @Transactional
    public PetResponse assignOwner(Integer id, AssignOwnerRequest request) {
        Pet pet = requirePet(id);
        Client client = requireClient(request.ownerId());
        if (pet.getOwner() != null && !pet.getOwner().getId().equals(client.getId())) {
            throw new IllegalArgumentException("This pet already has an assigned owner.");
        }
        client.registerPet(pet);
        return toResponse(pets.saveAndFlush(pet));
    }

    //DELETE PET ----------------------------------------------------------------------------------------------------
    @Transactional
    public void deletePet(Integer id) {
        Pet pet = requirePet(id);
        if (!pet.getRegistrations().isEmpty()) {
            throw new IllegalArgumentException("Pet has registrations and cannot be deleted.");
        }
        if (pet.getOwner() != null) {
            pet.getOwner().getPets().remove(pet);
        }
        pets.delete(pet);
        pets.flush();
    }

    private Pet requirePet(Integer id) {
        return pets.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found"));
    }

    private Client requireClient(Integer id) {
        return clients.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Client not found"));
    }

    private void apply(Pet pet, UpdatePetRequest request) {
        if (!Double.isFinite(request.weight()) || request.weight() <= 0) {
            throw new IllegalArgumentException("Weight must be a positive finite number.");
        }
        pet.setName(request.name());
        pet.setType(request.type());
        pet.setAge(request.age());
        pet.setWeight(request.weight());
    }

    private PetResponse toResponse(Pet pet) {
        Client owner = pet.getOwner();
        return new PetResponse(pet.getId(), pet.getName(), pet.getType(), pet.getAge(), pet.getWeight(),
                owner == null ? null : owner.getId(), owner == null ? null : owner.getName());
    }
}
