package web.controller;


import jakarta.validation.Valid;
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
}
