
package tn.mawdy.mawdybackend.repository;

import tn.mawdy.mawdybackend.entity.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UtilisateurRepository
        extends JpaRepository<Utilisateur, Long> {

    Optional<Utilisateur> findByEmail(String email);

    boolean existsByEmailIgnoreCase(String email);

    Optional<Utilisateur> findByEmailIgnoreCase(String email);
}
