package web.service;

import models.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import web.dto.RegistrationDTOs.*;
import web.repository.PetRepository;
import web.repository.RegistrationRepository;
import web.repository.UserRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class RegistrationService {
    private final RegistrationRepository registrations;
    private final PetRepository pets;
    private final UserRepository users;

    public RegistrationService(RegistrationRepository registrations, PetRepository pets, UserRepository users) {
        this.registrations = registrations;
        this.pets = pets;
        this.users = users;
    }

    public List<RegistrationResponse> getRegistrations(String name, Integer clientId, Integer specialistId) {
        List<Registration> result = name == null || name.isBlank()
                ? registrations.findAll() : registrations.findByPet_NameContainingIgnoreCase(name);
        return result.stream()
                .filter(registration -> clientId == null || registration.getClient() != null
                        && clientId.equals(registration.getClient().getId()))
                .filter(registration -> specialistId == null || specialist(registration) != null
                        && specialistId.equals(specialist(registration).getId()))
                .map(this::toResponse).toList();
    }

    public RegistrationResponse getRegistration(Integer id) { return toResponse(requireRegistration(id)); }

    public List<RegistrationResponse> getClientRegistrations(Integer id) {
        User user = requireUser(id);
        if (!(user instanceof Client client)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Client not found");
        }
        return client.getRegistrations().stream().map(this::toResponse).toList();
    }

    public List<RegistrationResponse> getPetRegistrations(Integer id) {
        return requirePet(id).getRegistrations().stream().map(this::toResponse).toList();
    }

    public List<RegistrationResponse> getVetRegistrations(Integer id) {
        User user = requireUser(id);
        if (!(user instanceof Vet vet)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vet not found");
        }
        return vet.getRegistrations().stream().map(this::toResponse).toList();
    }

    public List<RegistrationResponse> getGroomerRegistrations(Integer id) {
        User user = requireUser(id);
        if (!(user instanceof Groomer groomer)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Groomer not found");
        }
        return groomer.getRegistrations().stream().map(this::toResponse).toList();
    }

    //CREATE REGISTRATION -------------------------------------------------------------------------------------------
    @Transactional
    public RegistrationResponse createRegistration(CreateRegistrationRequest request) {
        validateDateTime(request.date(), request.time());
        Pet pet = requirePet(request.petId());
        User specialist = requireUser(request.specialistId());

        if (pet.getOwner() == null) {
            throw new IllegalArgumentException("Choose a pet with an owner.");
        }
        if (pet.getOwner().isBlocked()) {
            throw new IllegalArgumentException("The owner is blocked.");
        }
        if (specialist.isBlocked()) {
            throw new IllegalArgumentException("Choose an active specialist.");
        }

        Registration registration;
        if (specialist instanceof Vet vet) {
            registration = new Registration(request.date(), request.time(), pet.getOwner(), pet, vet);
        } else if (specialist instanceof Groomer groomer) {
            registration = new Registration(request.date(), request.time(), pet.getOwner(), pet, groomer);
        } else {
            throw new IllegalArgumentException("Choose a vet or groomer.");
        }

        return toResponse(registrations.saveAndFlush(registration));
    }

    //UPDATE REGISTRATION -------------------------------------------------------------------------------------------
    @Transactional
    public RegistrationResponse updateRegistration(Integer id, UpdateRegistrationRequest request) {
        Registration registration = requireRegistration(id);
        validateDateTime(request.date(), request.time());
        registration.setDate(request.date());
        registration.setTime(request.time());
        return toResponse(registrations.saveAndFlush(registration));
    }

    @Transactional
    public RegistrationResponse confirmRegistration(Integer id) {
        Registration registration = requireRegistration(id);
        if (registration.isCancelled()) {
            throw new IllegalArgumentException("Cancelled appointments cannot be confirmed.");
        }
        registration.confirm();
        return toResponse(registrations.saveAndFlush(registration));
    }

    @Transactional
    public RegistrationResponse cancelRegistration(Integer id) {
        Registration registration = requireRegistration(id);
        registration.cancel();
        return toResponse(registrations.saveAndFlush(registration));
    }

    //DELETE REGISTRATION -------------------------------------------------------------------------------------------
    @Transactional
    public void deleteRegistration(Integer id) {
        Registration registration = requireRegistration(id);
        if (registration.getClient() != null) {
            registration.getClient().getRegistrations().remove(registration);
        }
        if (registration.getPet() != null) {
            registration.getPet().getRegistrations().remove(registration);
        }
        if (registration.getVet() != null) {
            registration.getVet().getRegistrations().remove(registration);
        }
        if (registration.getGroomer() != null) {
            registration.getGroomer().getRegistrations().remove(registration);
        }
        registrations.delete(registration);
        registrations.flush();
    }

    private Registration requireRegistration(Integer id) {
        return registrations.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registration not found"));
    }

    private Pet requirePet(Integer id) {
        return pets.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pet not found"));
    }

    private User requireUser(Integer id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private void validateDateTime(String date, String time) {
        try {
            LocalDate.parse(date);
            LocalTime.parse(time);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Enter a valid date (yyyy-MM-dd) and time (HH:mm).");
        }
    }

    private User specialist(Registration registration) {
        return registration.getVet() != null ? registration.getVet() : registration.getGroomer();
    }

    private RegistrationResponse toResponse(Registration registration) {
        Client client = registration.getClient();
        Pet pet = registration.getPet();
        User specialist = specialist(registration);
        String type = specialist instanceof Vet ? "VET" : specialist instanceof Groomer ? "GROOMER" : null;
        return new RegistrationResponse(registration.getId(), registration.getDate(), registration.getTime(),
                client == null ? null : client.getId(), client == null ? null : client.getName(),
                pet == null ? null : pet.getId(), pet == null ? null : pet.getName(),
                specialist == null ? null : specialist.getId(), specialist == null ? null : specialist.getName(),
                type, registration.isConfirmed(), registration.isCancelled());
    }
}
