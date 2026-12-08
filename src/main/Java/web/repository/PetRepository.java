package web.repository;

import models.Pet;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PetRepository extends JpaRepository<Pet, Integer> {
    List<Pet> findByNameContainingIgnoreCase(String name);
    List<Pet> findByOwner_Id(Integer ownerId);
    List<Pet> findByOwner_IdAndNameContainingIgnoreCase(Integer ownerId, String name);
}