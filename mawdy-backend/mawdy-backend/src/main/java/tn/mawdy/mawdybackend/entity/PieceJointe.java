package tn.mawdy.mawdybackend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "PIECE_JOINTE")
public class PieceJointe {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "PIECE_JOINTE_ID")
    private Long pieceJointeId;

    @Column(name = "DOCUMENT_ID", nullable = false)
    private Long documentId;

    @Column(name = "NOM_FICHIER", nullable = false, length = 255)
    private String nomFichier;

    @Column(name = "CHEMIN_FICHIER", nullable = false, length = 1000)
    private String cheminFichier;

    @Column(name = "TYPE_MIME", nullable = false, length = 100)
    private String typeMime;

    @Column(name = "TAILLE_OCTETS", nullable = false)
    private Long tailleOctets;

    @Column(name = "HASH_SHA256", nullable = false, length = 64)
    private String hashSha256;

    @Column(name = "AJOUTE_PAR", nullable = false)
    private Long ajoutePar;

    @Column(name = "DATE_AJOUT", nullable = false)
    private LocalDateTime dateAjout;

    @Column(name = "TYPE_PIECE", nullable = false, length = 20)
    private String typePiece = "A_CLASSER";

    @Column(name = "DEPARTEMENT_ID")
    private Long departementId;

    public Long getPieceJointeId() {
        return pieceJointeId;
    }

    public void setPieceJointeId(Long pieceJointeId) {
        this.pieceJointeId = pieceJointeId;
    }

    public Long getDocumentId() {
        return documentId;
    }

    public void setDocumentId(Long documentId) {
        this.documentId = documentId;
    }

    public String getNomFichier() {
        return nomFichier;
    }

    public void setNomFichier(String nomFichier) {
        this.nomFichier = nomFichier;
    }

    public String getCheminFichier() {
        return cheminFichier;
    }

    public void setCheminFichier(String cheminFichier) {
        this.cheminFichier = cheminFichier;
    }

    public String getTypeMime() {
        return typeMime;
    }

    public void setTypeMime(String typeMime) {
        this.typeMime = typeMime;
    }

    public Long getTailleOctets() {
        return tailleOctets;
    }

    public void setTailleOctets(Long tailleOctets) {
        this.tailleOctets = tailleOctets;
    }

    public String getHashSha256() {
        return hashSha256;
    }

    public void setHashSha256(String hashSha256) {
        this.hashSha256 = hashSha256;
    }

    public Long getAjoutePar() {
        return ajoutePar;
    }

    public void setAjoutePar(Long ajoutePar) {
        this.ajoutePar = ajoutePar;
    }

    public LocalDateTime getDateAjout() {
        return dateAjout;
    }

    public void setDateAjout(LocalDateTime dateAjout) {
        this.dateAjout = dateAjout;
    }

    public String getTypePiece() {
        return typePiece;
    }

    public void setTypePiece(String typePiece) {
        this.typePiece = typePiece;
    }

    public Long getDepartementId() {
        return departementId;
    }

    public void setDepartementId(Long departementId) {
        this.departementId = departementId;
    }
}
