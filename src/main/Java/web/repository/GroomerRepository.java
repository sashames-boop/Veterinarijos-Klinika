package web.repository;

import models.Groomer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GroomerRepository extends JpaRepository<Groomer, Integer> {
    List<Groomer> findByNameContainingIgnoreCase(String name);
}