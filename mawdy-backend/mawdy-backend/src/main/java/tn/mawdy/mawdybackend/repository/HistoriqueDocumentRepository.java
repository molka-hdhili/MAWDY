package tn.mawdy.mawdybackend.repository;

import tn.mawdy.mawdybackend.entity.HistoriqueDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistoriqueDocumentRepository
        extends JpaRepository<HistoriqueDocument, Long> {

    List<HistoriqueDocument> findByDocumentIdOrderByDateActionDesc(
            Long documentId
    );

    List<HistoriqueDocument> findByUtilisateurIdOrderByDateActionDesc(
            Long utilisateurId
    );

    List<HistoriqueDocument> findAllByOrderByDateActionDesc();
}
