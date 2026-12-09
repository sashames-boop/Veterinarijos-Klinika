package web.controller;
import jakarta.validation.Valid;
import models.User;
import org.springframework.web.bind.annotation.*;
import web.dto.CompanyDTOs.*;
import web.service.CompanyService;
import java.util.List;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {
    private final CompanyService service;
    public CompanyController(CompanyService service){this.service=service;}
    @GetMapping public List<CompanyResponse> list(@RequestAttribute("currentUser") User user){return service.list(user);}
    @GetMapping("/{id}") public CompanyResponse get(@RequestAttribute("currentUser") User user,@PathVariable Integer id){return service.get(user,id);}
    @PatchMapping("/{id}/coordinates") public CompanyResponse coordinates(@RequestAttribute("currentUser") User user,
            @PathVariable Integer id,@Valid @RequestBody CoordinatesRequest request){return service.coordinates(user,id,request);}
}
