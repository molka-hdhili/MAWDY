package tn.mawdy.mawdybackend.repository;

import tn.mawdy.mawdybackend.entity.Dossier;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DossierRepository
        extends JpaRepository<Dossier, Long> {

    // Dossiers actuellement affectés à un département
    List<Dossier> findByDepartementActuelId(Long departementActuelId);

    // Dossiers créés par un utilisateur (pour Réception)
    List<Dossier> findByCreePar(Long creePar);

    List<Dossier> findByCreeParAndDepartementOrigineIdAndDepartementActuelIdNotOrderByDateCreationDesc(
            Long creePar, Long departementOrigineId, Long departementActuelId);

    // Dossiers créés depuis un département origine
    List<Dossier> findByDepartementOrigineId(Long departementOrigineId);

    /** Sérialise les transmissions/décisions qui modifient le dossier. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Dossier d where d.dossierId = :dossierId")
    java.util.Optional<Dossier> findByIdForUpdate(@Param("dossierId") Long dossierId);
}
