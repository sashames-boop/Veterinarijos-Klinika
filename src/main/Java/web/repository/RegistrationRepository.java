package web.repository;

import models.Registration;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RegistrationRepository extends JpaRepository<Registration, Integer> {
    List<Registration> findByPet_NameContainingIgnoreCase(String name);
    List<Registration> findByClient_Id(Integer clientId);
    List<Registration> findByVet_Id(Integer vetId);
    List<Registration> findByGroomer_Id(Integer groomerId);
    List<Registration> findByVet_Company_Manager_IdOrGroomer_Company_Manager_Id(Integer vetManagerId, Integer groomerManagerId);

//    @Query("SELECT r FROM Registration r "
//            + "LEFT JOIN r.vet v "
//            + "LEFT JOIN r.groomer g "
//            + "LEFT JOIN v.company vetCompany "
//            + "LEFT JOIN g.company groomerCompany "
//            + "WHERE vetCompany.manager.id = :managerId "
//            + "OR groomerCompany.manager.id = :managerId")
//    List<Registration> findByManagerId(@Param("managerId") Integer managerId);
}