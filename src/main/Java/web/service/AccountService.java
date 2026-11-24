package web.service;


import models.*;
import org.hibernate.usertype.UserType;
import org.springframework.data.crossstore.ChangeSetPersister;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import web.dto.AccountDTOs.*;
import web.repository.ClientRepository;
import web.repository.UserRepository;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class AccountService {
    private final UserRepository users;
    private final ClientRepository clients;

    public AccountService(UserRepository users, ClientRepository clients) {
        this.users = users;
        this.clients = clients;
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


    //CREATE USER ------------------------------------------------------------------------------------------
    @Transactional
    public AccountResponse createUser(CreateUserRequest request) {
        User user = switch (request.type()) {
            case CLIENT -> new Client();
            case VET -> new Vet();
            case GROOMER -> new Groomer();
            case ADMIN -> new Admin();
        };
        apply(user, new UpdateAccountRequest(request.name(), request.phone(), request.username(), request.email(),
                request.specialization()));user.setPassword(request.password());

        return toResponse(users.saveAndFlush(user));
    }


    //CREATE CLIENT -----------------------------------------------------------------------------------
    @Transactional
    public AccountResponse createClient(CreateClientRequest request) {
        return createUser(new CreateUserRequest(AccountType.CLIENT, request.name(), request.phone(), request.username(),
                request.password(), request.email(), null));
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

    //DELETE USER ------------------------------------------------------------------------------------------
    @Transactional
    public void deleteUser(Integer id) { delete(requireUser(id)); }

    //DELETE CLIENT ------------------------------------------------------------------------------------------
    @Transactional
    public void deleteClient(Integer id) { delete(requireClient(id)); }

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
                : "USER";

        String email = user instanceof Client client ? client.getEmail() : null;

        String specialization = user instanceof Vet vet ? vet.getSpecialization()
                : user instanceof Groomer groomer ? groomer.getSpecialization()
                : null;

        return new AccountResponse(user.getId(),type,user.getName(),user.getPhone(),
                user.getUsername(),user.isBlocked(),email,specialization);
    }
}
