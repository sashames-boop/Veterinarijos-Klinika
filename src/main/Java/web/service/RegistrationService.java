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
import java.util.Locale;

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

    public List<RegistrationResponse> getRegistrations(User user, String name, Integer clientId, Integer specialistId) {
        checkRegistrationFilters(user, clientId, specialistId);
        List<Registration> result;
        if (user instanceof Admin) {
            result = name == null || name.isBlank() ? registrations.findAll() : registrations.findByPet_NameContainingIgnoreCase(name);
        } else {
            result = getVisibleRegistrations(user);
        }
        String search = name == null ? "" : name.toLowerCase(Locale.ROOT);

        return result.stream()
                .filter(registration -> user instanceof Admin || search.isBlank()
                        || registration.getPet() != null && registration.getPet().getName() != null
                        && registration.getPet().getName().toLowerCase(Locale.ROOT).contains(search))
                .filter(registration -> clientId == null || registration.getClient() != null
                        && clientId.equals(registration.getClient().getId()))
                .filter(registration -> specialistId == null || specialist(registration) != null
                        && specialistId.equals(specialist(registration).getId()))
                .map(this::toResponse).toList();
    }

    public RegistrationResponse getRegistration(User user, Integer id) {
        Registration registration = requireRegistration(id);
        checkRegistrationAccess(user, registration);
        return toResponse(registration);
    }

    public List<RegistrationResponse> getClientRegistrations(User currentUser, Integer id) {
        checkRegistrationFilters(currentUser, id, null);
        User user = requireUser(id);
        if (!(user instanceof Client)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Client not found");
        }
        return getRegistrations(currentUser, "", id, null);
    }

    public List<RegistrationResponse> getPetRegistrations(User user, Integer id) {
        Pet pet = requirePet(id);
        if (user instanceof Client && (pet.getOwner() == null || !user.getId().equals(pet.getOwner().getId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot access this pet's registrations.");
        }
        return getVisibleRegistrations(user).stream()
                .filter(registration -> registration.getPet() != null && id.equals(registration.getPet().getId()))
                .map(this::toResponse).toList();
    }

    public List<RegistrationResponse> getVetRegistrations(User currentUser, Integer id) {
        checkRegistrationFilters(currentUser, null, id);
        User user = requireUser(id);
        if (!(user instanceof Vet)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vet not found");
        }
        return getRegistrations(currentUser, "", null, id);
    }

    public List<RegistrationResponse> getGroomerRegistrations(User currentUser, Integer id) {
        checkRegistrationFilters(currentUser, null, id);
        User user = requireUser(id);
        if (!(user instanceof Groomer)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Groomer not found");
        }
        return getRegistrations(currentUser, "", null, id);
    }

    //CREATE REGISTRATION -------------------------------------------------------------------------------------------
    @Transactional
    public RegistrationResponse createRegistration(User user, CreateRegistrationRequest request) {
        if (!(user instanceof Admin) && !(user instanceof Client)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only clients and admins can create registrations.");
        }
        validateDateTime(request.date(), request.time());
        Pet pet = requirePet(request.petId());
        if (user instanceof Client && (pet.getOwner() == null || !user.getId().equals(pet.getOwner().getId()))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only register your own pet.");
        }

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
    public RegistrationResponse confirmRegistration(User user, Integer id) {
        if (!(user instanceof Admin) && !(user instanceof Vet) && !(user instanceof Groomer) && !(user instanceof Manager)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only specialists, managers and admins can confirm registrations.");
        }
        Registration registration = requireRegistration(id);
        checkRegistrationAccess(user, registration);
        if (registration.isCancelled()) {
            throw new IllegalArgumentException("Cancelled appointments cannot be confirmed.");
        }
        registration.confirm();
        return toResponse(registrations.saveAndFlush(registration));
    }

    @Transactional
    public RegistrationResponse cancelRegistration(User user, Integer id) {
        Registration registration = requireRegistration(id);
        checkRegistrationAccess(user, registration);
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

    private List<Registration> getVisibleRegistrations(User user) {
        if (user instanceof Admin) {
            return registrations.findAll();
        }
        if (user instanceof Client) {
            return registrations.findByClient_Id(user.getId());
        }
        if (user instanceof Vet) {
            return registrations.findByVet_Id(user.getId());
        }
        if (user instanceof Groomer) {
            return registrations.findByGroomer_Id(user.getId());
        }
        if (user instanceof Manager) {
            return registrations.findByVet_Company_Manager_IdOrGroomer_Company_Manager_Id(user.getId(), user.getId());
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Registration access denied.");
    }

    private void checkRegistrationFilters(User user, Integer clientId, Integer specialistId) {
        if (user instanceof Client && clientId != null && !user.getId().equals(clientId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot access another client's registrations.");
        }
        if ((user instanceof Vet || user instanceof Groomer) && specialistId != null && !user.getId().equals(specialistId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot access another specialist's registrations.");
        }
    }

    private void checkRegistrationAccess(User user, Registration registration) {
        if (user instanceof Admin) {
            return;
        }
        if (user instanceof Client && registration.getClient() != null && user.getId().equals(registration.getClient().getId())) {
            return;
        }
        User employee = specialist(registration);
        if ((user instanceof Vet || user instanceof Groomer) && employee != null && user.getId().equals(employee.getId())) {
            return;
        }
        if (user instanceof Manager && (managesCompany(user, registration.getVet() == null ? null : registration.getVet().getCompany())
                || managesCompany(user, registration.getGroomer() == null ? null : registration.getGroomer().getCompany()))) {
            return;
        }
        throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot access this registration.");
    }

    private boolean managesCompany(User user, Company company) {
        return company != null && company.getManager() != null && user.getId().equals(company.getManager().getId());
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
