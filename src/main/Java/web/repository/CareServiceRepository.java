package web.repository;

import models.CareService;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CareServiceRepository extends JpaRepository<CareService, Integer> {
    List<CareService> findByActiveTrueAndCompany_ActiveTrue();
    List<CareService> findByCompany_Manager_Id(Integer managerId);
    List<CareService> findDistinctByEmployees_Id(Integer employeeId);
}
