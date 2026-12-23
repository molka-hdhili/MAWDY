
package tn.mawdy.mawdybackend.repository;

import tn.mawdy.mawdybackend.entity.PieceJointe;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PieceJointeRepository
        extends JpaRepository<PieceJointe, Long> {

    List<PieceJointe> findByDocumentId(Long documentId);

    List<PieceJointe> findByDocumentIdAndTypePieceAndDepartementId(
            Long documentId,
            String typePiece,
            Long departementId
    );

    boolean existsByDocumentIdAndTypePieceAndDepartementIdAndAjoutePar(
            Long documentId,
            String typePiece,
            Long departementId,
            Long ajoutePar
    );
}
