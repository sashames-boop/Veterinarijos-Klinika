package web.service;

import models.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import web.dto.CareServiceDTOs.*;
import web.repository.CareServiceRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class CareServiceService {
    private final CareServiceRepository services;

    public CareServiceService(CareServiceRepository services) {
        this.services = services;
    }

    public List<CareServiceResponse> getServices(User user, String name) {
        checkUser(user);
        List<CareService> result;
        if (user instanceof Admin) {
            result = services.findAll();
        } else if (user instanceof Client) {
            result = services.findByActiveTrueAndCompany_ActiveTrue();
        } else if (user instanceof Manager) {
            result = services.findByCompany_Manager_Id(user.getId());
        } else {
            result = services.findDistinctByEmployees_Id(user.getId());
        }
        String search = name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
        return result.stream().filter(service -> service.getName().toLowerCase(Locale.ROOT).contains(search))
                .sorted(Comparator.comparing(CareService::getName).thenComparing(CareService::getId))
                .map(service -> toResponse(user, service)).toList();
    }

    public CareServiceResponse getService(User user, Integer id) {
        checkUser(user);
        CareService service = services.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found."));
        boolean allowed = user instanceof Admin
                || user instanceof Client && service.isActive() && service.getCompany().isActive()
                || user instanceof Manager && service.getCompany().getManager().getId().equals(user.getId())
                || (user instanceof Vet || user instanceof Groomer) && service.getEmployees().stream()
                        .anyMatch(employee -> employee.getId().equals(user.getId()));
        if (!allowed) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found.");
        return toResponse(user, service);
    }

    private void checkUser(User user) {
        if (user == null || user.isBlocked()
                || !(user instanceof Admin || user instanceof Client || user instanceof Manager
                || user instanceof Vet || user instanceof Groomer)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Service access denied.");
        }
    }

    private CareServiceResponse toResponse(User user, CareService service) {
        Company company = service.getCompany();
        List<EmployeeResponse> employees = service.getEmployees().stream()
                .filter(employee -> !employee.isBlocked() || user instanceof Admin || user instanceof Manager)
                .map(employee -> new EmployeeResponse(employee.getId(), employee.getName())).toList();
        return new CareServiceResponse(service.getId(), service.getName(), service.getDescription(), service.getType(),
                service.getPrice(), service.getDurationMinutes(), service.isActive(), company.getId(), company.getName(),
                company.getCity(), company.getAddress(), List.copyOf(service.getPetTypes()),
                List.copyOf(service.getPetSizes()), employees);
    }
}
