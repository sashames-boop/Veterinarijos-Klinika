package web.service;


import models.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import security.Passwords;
import web.dto.AccountDTOs.*;
import web.repository.ClientRepository;
import web.repository.UserRepository;
import web.repository.VetRepository;
import web.repository.GroomerRepository;
import web.repository.AdminRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class AccountService {
    private final UserRepository users;
    private final ClientRepository clients;
    private final VetRepository vets;
    private final GroomerRepository groomers;
    private final AdminRepository admins;

    public AccountService(UserRepository users, ClientRepository clients, VetRepository vets,
                          GroomerRepository groomers, AdminRepository admins) {
        this.users = users;
        this.clients = clients;
        this.vets = vets;
        this.groomers = groomers;
        this.admins = admins;
    }

    //LOGIN ---------------------------------------------------------------------------------------------------------
    public AccountResponse login(LoginRequest request) {
        User user = users.findByUsername(request.username().trim()).orElse(null);

        if (user == null || !Passwords.matches(request.password(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username or password.");
        }
        if (user.isBlocked()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account is blocked.");
        }

        return toResponse(user);
    }

    public List<AccountResponse> getUsers(String name) {
        List<User> result = name == null || name.isBlank() ? users.findAll() : users.findByNameContainingIgnoreCase(name);
        return result.stream().map(this::toResponse).toList();
    }

    public List<AccountResponse> getClients(String q) {
        List<Client> result = q == null || q.isBlank() ? clients.findAll() : clients.findByNameContainingIgnoreCase(q);
        return result.stream().map(this::toResponse).toList();
    }

    public AccountResponse getUser(Integer id) {
        return toResponse(requireUser(id));
    }

    public AccountResponse getClient(Integer id) {
        return toResponse(requireClient(id));
    }

    public List<AccountResponse> getVets(String name) {
        List<Vet> result = name == null || name.isBlank() ? vets.findAll() : vets.findByNameContainingIgnoreCase(name);
        return result.stream().map(this::toResponse).toList();
    }

    public List<AccountResponse> getGroomers(String name) {
        List<Groomer> result = name == null || name.isBlank() ? groomers.findAll() : groomers.findByNameContainingIgnoreCase(name);
        return result.stream().map(this::toResponse).toList();
    }

    public List<AccountResponse> getAdmins(String name) {
        List<Admin> result = name == null || name.isBlank() ? admins.findAll() : admins.findByNameContainingIgnoreCase(name);
        return result.stream().map(this::toResponse).toList();
    }

    public AccountResponse getVet(Integer id) { return toResponse(requireVet(id)); }

    public AccountResponse getGroomer(Integer id) { return toResponse(requireGroomer(id)); }

    public AccountResponse getAdmin(Integer id) { return toResponse(requireAdmin(id)); }


    //CREATE USER ------------------------------------------------------------------------------------------
    @Transactional
    public AccountResponse createUser(CreateUserRequest request) {
        User user = switch (request.type()) {
            case CLIENT -> new Client();
            case VET -> new Vet();
            case GROOMER -> new Groomer();
            case ADMIN -> new Admin();
            case MANAGER -> new Manager();
        };
        apply(user, new UpdateAccountRequest(request.name(), request.phone(), request.username(), request.email(),
                request.specialization()));user.setPassword(Passwords.hash(request.password()));

        return toResponse(users.saveAndFlush(user));
    }


    //CREATE CLIENT -----------------------------------------------------------------------------------
    @Transactional
    public AccountResponse createClient(CreateClientRequest request) {
        return createUser(new CreateUserRequest(AccountType.CLIENT, request.name(), request.phone(), request.username(),
                request.password(), request.email(), null));
    }

    //CREATE SPECIALISTS AND ADMIN -------------------------------------------------------------------------
    @Transactional
    public AccountResponse createVet(CreateSpecialistRequest request) {
        return createUser(new CreateUserRequest(AccountType.VET, request.name(), request.phone(), request.username(),
                request.password(), null, request.specialization()));
    }

    @Transactional
    public AccountResponse createGroomer(CreateSpecialistRequest request) {
        return createUser(new CreateUserRequest(AccountType.GROOMER, request.name(), request.phone(), request.username(),
                request.password(), null, request.specialization()));
    }

    @Transactional
    public AccountResponse createAdmin(CreateAdminRequest request) {
        return createUser(new CreateUserRequest(AccountType.ADMIN, request.name(), request.phone(), request.username(),
                request.password(), null, null));
    }


    //UPDATE USER ------------------------------------------------------------------------------------------
    @Transactional
    public AccountResponse updateUser(Integer id, UpdateAccountRequest request) {
        User user = requireUser(id);
        apply(user, request);
        return toResponse(users.saveAndFlush(user));
    }

    //UPDATE CLIENT ------------------------------------------------------------------------------------------
    @Transactional
    public AccountResponse updateClient(Integer id, UpdateAccountRequest request) {
        Client client = requireClient(id);
        apply(client, request);
        return toResponse(users.saveAndFlush(client));
    }

    @Transactional
    public AccountResponse updateVet(Integer id, UpdateAccountRequest request) {
        Vet vet = requireVet(id);
        apply(vet, request);
        return toResponse(users.saveAndFlush(vet));
    }

    @Transactional
    public AccountResponse updateGroomer(Integer id, UpdateAccountRequest request) {
        Groomer groomer = requireGroomer(id);
        apply(groomer, request);
        return toResponse(users.saveAndFlush(groomer));
    }

    @Transactional
    public AccountResponse updateAdmin(Integer id, UpdateAccountRequest request) {
        Admin admin = requireAdmin(id);
        apply(admin, request);
        return toResponse(users.saveAndFlush(admin));
    }

    @Transactional
    public AccountResponse updateUserBlocked(Integer id, UpdateBlockedRequest request) {
        User user = requireUser(id);
        user.setBlocked(request.blocked());
        return toResponse(users.saveAndFlush(user));
    }

    //DELETE USER ------------------------------------------------------------------------------------------
    @Transactional
    public void deleteUser(Integer id) { delete(requireUser(id)); }

    //DELETE CLIENT ------------------------------------------------------------------------------------------
    @Transactional
    public void deleteClient(Integer id) { delete(requireClient(id)); }

    @Transactional
    public void deleteVet(Integer id) { delete(requireVet(id)); }

    @Transactional
    public void deleteGroomer(Integer id) { delete(requireGroomer(id)); }

    @Transactional
    public void deleteAdmin(Integer id) { delete(requireAdmin(id)); }

    private User requireUser(Integer id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private Client requireClient(Integer id) {
        User user = requireUser(id);
        if(!(user instanceof Client client)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Client not found");
        }
        return client;
    }

    private Vet requireVet(Integer id) {
        User user = requireUser(id);
        if (!(user instanceof Vet vet)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Vet not found");
        }
        return vet;
    }

    private Groomer requireGroomer(Integer id) {
        User user = requireUser(id);
        if (!(user instanceof Groomer groomer)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Groomer not found");
        }
        return groomer;
    }

    private Admin requireAdmin(Integer id) {
        User user = requireUser(id);
        if (!(user instanceof Admin admin)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Admin not found");
        }
        return admin;
    }

    private void apply(User user, UpdateAccountRequest request) {
        users.findByUsername(request.username()).ifPresent(existing ->{
            if(!existing.getId().equals(user.getId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Username already exists");
            }
        });

        if(user instanceof Client client) {
            requireText(request.email(), "Client must have email assigned.");
            client.setEmail(request.email());
        }

        if(user instanceof Vet vet) {
            requireText(request.specialization(), "Vet must have specialization assigned.");
            vet.setSpecialization(request.specialization());
        }

        if(user instanceof Groomer groomer) {
            requireText(request.specialization(), "Groomer must have specialization assigned.");
            groomer.setSpecialization(request.specialization());
        }

        user.setName(request.name());
        user.setPhone(request.phone());
        user.setUsername(request.username());
    }

    private void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
    }

    private void delete(User user) {
        boolean hasRelations = false;

        if(user instanceof Client client) {
            hasRelations = !client.getPets().isEmpty() || !client.getRegistrations().isEmpty();
        } else if (user instanceof Vet vet) {
            hasRelations = !vet.getRegistrations().isEmpty();
        } else if (user instanceof Groomer groomer) {
            hasRelations = !groomer.getRegistrations().isEmpty();
        }

        if(hasRelations) {
            throw new IllegalArgumentException("User has pets and/or registrations and cannot be deleted.");
        }

        users.delete(user);
        users.flush();
    }

    private AccountResponse toResponse(User user) {
        String type = user instanceof Client ? "CLIENT"
                : user instanceof Vet ? "VET"
                : user instanceof Groomer ? "GROOMER"
                : user instanceof Admin ? "ADMIN"
                : user instanceof Manager ? "MANAGER"
                : "USER";

        String email = user instanceof Client client ? client.getEmail() : null;

        String specialization = user instanceof Vet vet ? vet.getSpecialization()
                : user instanceof Groomer groomer ? groomer.getSpecialization()
                : null;

        return new AccountResponse(user.getId(),type,user.getName(),user.getPhone(),
                user.getUsername(),user.isBlocked(),email,specialization);
    }
}
