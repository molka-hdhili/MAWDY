
package tn.mawdy.mawdybackend.repository;

import tn.mawdy.mawdybackend.entity.Document;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

@Repository
public interface DocumentRepository
        extends JpaRepository<Document, Long> {

    // Recuperer tous les documents d'un dossier
    List<Document> findByDossierId(Long dossierId);

    // Recuperer les documents affectes a un departement
    List<Document> findByDepartementActuelId(Long departementActuelId);

    /** Verrouille la ligne pendant une décision métier afin de refuser les décisions concurrentes. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Document d where d.documentId = :documentId")
    Optional<Document> findByIdForUpdate(@Param("documentId") Long documentId);
}
