package tn.mawdy.mawdybackend.repository;

import tn.mawdy.mawdybackend.entity.HistoriqueTransmission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistoriqueTransmissionRepository
        extends JpaRepository<HistoriqueTransmission, Long> {

    // Historique complet d'un dossier
    List<HistoriqueTransmission>
    findByDossierIdOrderByDateTransmissionDesc(Long dossierId);

    // Dossiers transmis par un département
    List<HistoriqueTransmission>
    findByDepartementSourceIdOrderByDateTransmissionDesc(
            Long departementSourceId
    );

    // Dossiers reçus par un département
    List<HistoriqueTransmission>
    findByDepartementDestinationIdOrderByDateTransmissionDesc(
            Long departementDestinationId
    );

    // Transmissions d'un dossier depuis un département précis
    List<HistoriqueTransmission>
    findByDossierIdAndDepartementSourceIdOrderByDateTransmissionDesc(
            Long dossierId,
            Long departementSourceId
    );
}