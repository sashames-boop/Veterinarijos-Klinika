package web.service;

import models.Admin;
import models.Client;
import models.Pet;
import models.User;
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

    public List<PetResponse> getPets(User user, String name, Integer ownerId) {
        ownerId = getOwnerId(user, ownerId);
        List<Pet> result;
        if (ownerId != null) {
            result = name == null || name.isBlank() ? pets.findByOwner_Id(ownerId)
                    : pets.findByOwner_IdAndNameContainingIgnoreCase(ownerId, name);
        } else {
            result = name == null || name.isBlank() ? pets.findAll() : pets.findByNameContainingIgnoreCase(name);
        }
        return result.stream().map(this::toResponse).toList();
    }

    public List<PetResponse> getClientPets(User user, Integer id) {
        Client client = requireClient(getOwnerId(user, id));
        return client.getPets().stream().map(this::toResponse).toList();
    }

    public PetResponse getPet(User user, Integer id) {
        Pet pet = requirePet(id);
        checkPetAccess(user, pet);
        return toResponse(pet);
    }

    //CREATE PET ----------------------------------------------------------------------------------------------------
    @Transactional
    public PetResponse createPet(User user, CreatePetRequest request) {
        Integer ownerId = getOwnerId(user, request.ownerId());
        Pet pet = new Pet();
        apply(pet, new UpdatePetRequest(request.name(), request.type(), request.age(), request.weight()));
        if (ownerId != null) {
            requireClient(ownerId).registerPet(pet);
        }
        return toResponse(pets.saveAndFlush(pet));
    }

    //UPDATE PET ----------------------------------------------------------------------------------------------------
    @Transactional
    public PetResponse updatePet(User user, Integer id, UpdatePetRequest request) {
        Pet pet = requirePet(id);
        checkPetAccess(user, pet);
        apply(pet, request);
        return toResponse(pets.saveAndFlush(pet));
    }

    @Transactional
    public PetResponse assignOwner(User user, Integer id, AssignOwnerRequest request) {
        if (!(user instanceof Admin)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only admins can assign pet owners.");
        }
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
    public void deletePet(User user, Integer id) {
        Pet pet = requirePet(id);
        checkPetAccess(user, pet);
        if (!pet.getRegistrations().isEmpty()) {
            throw new IllegalArgumentException("Pet has registrations and cannot be deleted.");
        }
        if (pet.getOwner() != null) {
            pet.getOwner().getPets().remove(pet);
        }
        pets.delete(pet);
        pets.flush();
    }

    private Integer getOwnerId(User user, Integer ownerId) {
        if (user instanceof Admin) {
            return ownerId;
        }
        if (user instanceof Client && (ownerId == null || ownerId.equals(user.getId()))) {
            return user.getId();
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot access this client's pets.");
    }

    private void checkPetAccess(User user, Pet pet) {
        if (user instanceof Admin) {
            return;
        }
        if (user instanceof Client && pet.getOwner() != null && user.getId().equals(pet.getOwner().getId())) {
            return;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot access this pet.");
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
