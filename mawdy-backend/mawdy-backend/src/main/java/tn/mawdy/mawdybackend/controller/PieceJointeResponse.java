
package tn.mawdy.mawdybackend.controller;

import tn.mawdy.mawdybackend.entity.PieceJointe;

import java.time.LocalDateTime;

public record PieceJointeResponse(
        Long pieceJointeId,
        Long documentId,
        String nomFichier,
        String typeMime,
        Long tailleOctets,
        Long ajoutePar,
        LocalDateTime dateAjout,
        String typePiece,
        Long departementId
) {

    public static PieceJointeResponse depuis(PieceJointe piece) {

        return new PieceJointeResponse(
                piece.getPieceJointeId(),
                piece.getDocumentId(),
                piece.getNomFichier(),
                piece.getTypeMime(),
                piece.getTailleOctets(),
                piece.getAjoutePar(),
                piece.getDateAjout(),
                piece.getTypePiece(),
                piece.getDepartementId()
        );
    }
}
