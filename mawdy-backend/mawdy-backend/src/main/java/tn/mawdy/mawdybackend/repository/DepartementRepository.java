package tn.mawdy.mawdybackend.repository;

import tn.mawdy.mawdybackend.entity.Departement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DepartementRepository extends JpaRepository<Departement, Long> {

    Optional<Departement> findByNomIgnoreCase(String nom);

    boolean existsByNomIgnoreCase(String nom);
}