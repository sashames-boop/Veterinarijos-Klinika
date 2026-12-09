package web.controller;
import jakarta.validation.Valid;
import models.User;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import web.dto.WorkScheduleDTOs.*;
import web.service.WorkScheduleService;
import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/employees/{employeeId}/schedule")
public class WorkScheduleController {
    private final WorkScheduleService service;
    public WorkScheduleController(WorkScheduleService service) { this.service = service; }
    @GetMapping public List<ScheduleResponse> list(@RequestAttribute("currentUser") User user, @PathVariable Integer employeeId) {
        return service.list(user, employeeId);
    }
    @PostMapping public ResponseEntity<ScheduleResponse> create(@RequestAttribute("currentUser") User user,
            @PathVariable Integer employeeId, @Valid @RequestBody ScheduleRequest request) {
        ScheduleResponse result = service.save(user, employeeId, null, request);
        return ResponseEntity.created(URI.create("/api/employees/" + employeeId + "/schedule/" + result.id())).body(result);
    }
    @GetMapping("/{id}") public ScheduleResponse get(@RequestAttribute("currentUser") User user,@PathVariable Integer employeeId,@PathVariable Integer id){return service.get(user,employeeId,id);}
    @PutMapping("/{id}") public ScheduleResponse update(@RequestAttribute("currentUser") User user, @PathVariable Integer employeeId,
            @PathVariable Integer id, @Valid @RequestBody ScheduleRequest request) {
        return service.save(user, employeeId, id, request);
    }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestAttribute("currentUser") User user, @PathVariable Integer employeeId, @PathVariable Integer id) {
        service.delete(user, employeeId, id);
    }
}
