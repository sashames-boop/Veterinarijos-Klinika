package web.service;

import models.Incident;
import models.IncidentStatus;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import web.dto.IncidentDTOs.*;
import web.repository.IncidentRepository;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class IncidentService {
    private final IncidentRepository incidents;

    public IncidentService(IncidentRepository incidents) {
        this.incidents = incidents;
    }

    public List<IncidentResponse> getIncidents(String comment, IncidentStatus status) {
        List<Incident> result = comment == null || comment.isBlank()
                ? incidents.findAll() : incidents.findByCommentContainingIgnoreCase(comment);
        return result.stream().filter(incident -> status == null || incident.getStatus() == status)
                .map(this::toResponse).toList();
    }

    public IncidentResponse getIncident(Integer id) { return toResponse(requireIncident(id)); }

    //CREATE INCIDENT -----------------------------------------------------------------------------------------------
    @Transactional
    public IncidentResponse createIncident(CreateIncidentRequest request) {
        LocalDateTime now = LocalDateTime.now().withNano(0);
        Incident incident = new Incident(now, now, request.status(), request.comment().trim());
        return toResponse(incidents.saveAndFlush(incident));
    }

    //UPDATE INCIDENT -----------------------------------------------------------------------------------------------
    @Transactional
    public IncidentResponse updateIncident(Integer id, UpdateIncidentRequest request) {
        Incident incident = requireIncident(id);
        incident.setComment(request.comment().trim());
        incident.setStatus(request.status());
        incident.setModificationDate(LocalDateTime.now().withNano(0));
        return toResponse(incidents.saveAndFlush(incident));
    }

    //DELETE INCIDENT -----------------------------------------------------------------------------------------------
    @Transactional
    public void deleteIncident(Integer id) {
        Incident incident = requireIncident(id);
        incidents.delete(incident);
        incidents.flush();
    }

    private Incident requireIncident(Integer id) {
        return incidents.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Incident not found"));
    }

    private IncidentResponse toResponse(Incident incident) {
        return new IncidentResponse(incident.getId(), incident.getComment(), incident.getStatus(),
                incident.getRegistrationDate(), incident.getModificationDate());
    }
}
