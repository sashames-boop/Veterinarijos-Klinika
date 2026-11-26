package web.controller;

import jakarta.validation.Valid;
import models.IncidentStatus;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import web.dto.IncidentDTOs.*;
import web.service.IncidentService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
public class IncidentController {
    private final IncidentService service;

    public IncidentController(IncidentService service) {
        this.service = service;
    }

    @GetMapping("/incidents")
    public List<IncidentResponse> getIncidents(@RequestParam(name = "comment", defaultValue = "") String comment,
            @RequestParam(name = "status", required = false) IncidentStatus status) {
        return service.getIncidents(comment, status);
    }
    @GetMapping("/incidents/{id}")
    public IncidentResponse getIncident(@PathVariable("id") Integer id) {
        return service.getIncident(id);
    }
    @PostMapping("/incidents")
    public ResponseEntity<IncidentResponse> createIncident(@Valid @RequestBody CreateIncidentRequest request) {
        IncidentResponse response = service.createIncident(request);
        return ResponseEntity.created(URI.create("/api/incidents/" + response.id())).body(response);
    }
    @PutMapping("/incidents/{id}")
    public IncidentResponse updateIncident(@PathVariable("id") Integer id, @Valid @RequestBody UpdateIncidentRequest request) {
        return service.updateIncident(id, request);
    }
    @DeleteMapping("/incidents/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteIncident(@PathVariable("id") Integer id) {
        service.deleteIncident(id);
    }

    @GetMapping("/incident-statuses")
    public List<IncidentStatus> getIncidentStatuses() {
        return List.of(IncidentStatus.values());
    }
}
