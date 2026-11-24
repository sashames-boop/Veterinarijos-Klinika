package web.repository;

import models.Vet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface VetRepository extends JpaRepository<Vet, Integer> {
    List<Vet> findByNameContainingIgnoreCase(String name);
}