package web.controller;


import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import models.User;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import web.dto.AccountDTOs.*;
import web.service.AccountService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
public class AccountController {
    private final AccountService service;

    public AccountController(AccountService service) {
        this.service = service;
    }



    //LOGIN AND LOGOUT ----------------------------------------------------------------------------------------------
    @PostMapping("/login")
    public AccountResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest httpRequest) {
        AccountResponse response = service.login(request);
        HttpSession session = httpRequest.getSession();
        httpRequest.changeSessionId();
        session.setAttribute("userId", response.id());
        return response;
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    @GetMapping("/me")
    public AccountResponse getCurrentUser(@RequestAttribute("currentUser") User user) {
        return service.getUser(user.getId());
    }

    @GetMapping("/users")
    public List<AccountResponse> getUsers(@RequestParam(name = "name", defaultValue = "") String name) {
        return service.getUsers(name);
    }
    @GetMapping("/users/{id}")
    public AccountResponse getUser(@PathVariable("id") Integer id) {
        return service.getUser(id);
    }
    @PostMapping("/users")
    public ResponseEntity<AccountResponse> createUser(@Valid @RequestBody CreateUserRequest request) { //valid tikrina DTO anotacijas
        AccountResponse response = service.createUser(request);
        return ResponseEntity.created(URI.create("/api/users/" + response.id())).body(response);
    }
    @PutMapping("/users/{id}")
    public AccountResponse updateUser(@PathVariable("id") Integer id, @Valid @RequestBody UpdateAccountRequest request) {
        return service.updateUser(id, request);
    }
    @DeleteMapping("/users/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable("id") Integer id) {
        service.deleteUser(id);
    }
    //CLIENT---------------------------------------------------------------------------------------------------------
    @GetMapping("/clients")
    public List<AccountResponse> getClients(@RequestParam(name = "name", defaultValue = "") String name) {
        return service.getClients(name);
    }
    @GetMapping("/clients/{id}")
    public AccountResponse getClient(@PathVariable("id") Integer id) {
        return service.getClient(id);
    }
    @PostMapping("/clients")
    public ResponseEntity<AccountResponse> createClient(@Valid @RequestBody CreateClientRequest request) {
        AccountResponse response = service.createClient(request);
        return ResponseEntity.created(URI.create("/api/clients/" + response.id())).body(response);
    }
    @PutMapping("/clients/{id}")
    public AccountResponse updateClient(@PathVariable("id") Integer id, @Valid @RequestBody UpdateAccountRequest request) {
        return service.updateClient(id, request);
    }
    @DeleteMapping("/clients/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteClient(@PathVariable("id") Integer id) {
        service.deleteClient(id);
    }

    //VET------------------------------------------------------------------------------------------------------------
    @GetMapping("/vets")
    public List<AccountResponse> getVets(@RequestParam(name = "name", defaultValue = "") String name) {
        return service.getVets(name);
    }
    @GetMapping("/vets/{id}")
    public AccountResponse getVet(@PathVariable("id") Integer id) {
        return service.getVet(id);
    }
    @PostMapping("/vets")
    public ResponseEntity<AccountResponse> createVet(@Valid @RequestBody CreateSpecialistRequest request) {
        AccountResponse response = service.createVet(request);
        return ResponseEntity.created(URI.create("/api/vets/" + response.id())).body(response);
    }
    @PutMapping("/vets/{id}")
    public AccountResponse updateVet(@PathVariable("id") Integer id, @Valid @RequestBody UpdateAccountRequest request) {
        return service.updateVet(id, request);
    }
    @DeleteMapping("/vets/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteVet(@PathVariable("id") Integer id) {
        service.deleteVet(id);
    }

    //GROOMER--------------------------------------------------------------------------------------------------------
    @GetMapping("/groomers")
    public List<AccountResponse> getGroomers(@RequestParam(name = "name", defaultValue = "") String name) {
        return service.getGroomers(name);
    }
    @GetMapping("/groomers/{id}")
    public AccountResponse getGroomer(@PathVariable("id") Integer id) {
        return service.getGroomer(id);
    }
    @PostMapping("/groomers")
    public ResponseEntity<AccountResponse> createGroomer(@Valid @RequestBody CreateSpecialistRequest request) {
        AccountResponse response = service.createGroomer(request);
        return ResponseEntity.created(URI.create("/api/groomers/" + response.id())).body(response);
    }
    @PutMapping("/groomers/{id}")
    public AccountResponse updateGroomer(@PathVariable("id") Integer id, @Valid @RequestBody UpdateAccountRequest request) {
        return service.updateGroomer(id, request);
    }
    @DeleteMapping("/groomers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGroomer(@PathVariable("id") Integer id) {
        service.deleteGroomer(id);
    }

    //ADMIN----------------------------------------------------------------------------------------------------------
    @GetMapping("/admins")
    public List<AccountResponse> getAdmins(@RequestParam(name = "name", defaultValue = "") String name) {
        return service.getAdmins(name);
    }
    @GetMapping("/admins/{id}")
    public AccountResponse getAdmin(@PathVariable("id") Integer id) {
        return service.getAdmin(id);
    }
    @PostMapping("/admins")
    public ResponseEntity<AccountResponse> createAdmin(@Valid @RequestBody CreateAdminRequest request) {
        AccountResponse response = service.createAdmin(request);
        return ResponseEntity.created(URI.create("/api/admins/" + response.id())).body(response);
    }
    @PutMapping("/admins/{id}")
    public AccountResponse updateAdmin(@PathVariable("id") Integer id, @Valid @RequestBody UpdateAccountRequest request) {
        return service.updateAdmin(id, request);
    }
    @DeleteMapping("/admins/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteAdmin(@PathVariable("id") Integer id) {
        service.deleteAdmin(id);
    }

    @PatchMapping("/users/{id}/blocked")
    public AccountResponse updateUserBlocked(@PathVariable("id") Integer id, @Valid @RequestBody UpdateBlockedRequest request) {
        return service.updateUserBlocked(id, request);
    }

    @GetMapping("/account-types")
    public List<AccountType> getAccountTypes() {
        return List.of(AccountType.values());
    }
}
