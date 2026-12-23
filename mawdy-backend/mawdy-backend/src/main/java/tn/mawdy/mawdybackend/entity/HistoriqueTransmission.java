
package tn.mawdy.mawdybackend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "HISTORIQUE_TRANSMISSION")
public class HistoriqueTransmission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "TRANSMISSION_ID")
    private Long transmissionId;

    @Column(name = "DOSSIER_ID", nullable = false)
    private Long dossierId;

    @Column(name = "DEPARTEMENT_SOURCE_ID", nullable = false)
    private Long departementSourceId;

    @Column(name = "DEPARTEMENT_DESTINATION_ID", nullable = false)
    private Long departementDestinationId;

    @Column(name = "UTILISATEUR_ID", nullable = false)
    private Long utilisateurId;

    @Column(name = "DATE_TRANSMISSION", nullable = false)
    private LocalDateTime dateTransmission;

    @Column(name = "COMMENTAIRE")
    private String commentaire;

    public Long getTransmissionId() {
        return transmissionId;
    }

    public Long getDossierId() {
        return dossierId;
    }

    public void setDossierId(Long dossierId) {
        this.dossierId = dossierId;
    }

    public Long getDepartementSourceId() {
        return departementSourceId;
    }

    public void setDepartementSourceId(Long departementSourceId) {
        this.departementSourceId = departementSourceId;
    }

    public Long getDepartementDestinationId() {
        return departementDestinationId;
    }

    public void setDepartementDestinationId(Long departementDestinationId) {
        this.departementDestinationId = departementDestinationId;
    }

    public Long getUtilisateurId() {
        return utilisateurId;
    }

    public void setUtilisateurId(Long utilisateurId) {
        this.utilisateurId = utilisateurId;
    }

    public LocalDateTime getDateTransmission() {
        return dateTransmission;
    }

    public void setDateTransmission(LocalDateTime dateTransmission) {
        this.dateTransmission = dateTransmission;
    }

    public String getCommentaire() {
        return commentaire;
    }

    public void setCommentaire(String commentaire) {
        this.commentaire = commentaire;
    }
}
