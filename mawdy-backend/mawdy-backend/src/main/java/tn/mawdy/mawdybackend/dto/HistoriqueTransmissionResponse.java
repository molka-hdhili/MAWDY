package tn.mawdy.mawdybackend.dto;

import java.time.LocalDateTime;

public class HistoriqueTransmissionResponse {

    private Long transmissionId;
    private Long dossierId;
    private String nomDossier;
    private String departementSource;
    private String departementDestination;
    private String utilisateur;
    private LocalDateTime dateTransmission;
    private String commentaire;

    public HistoriqueTransmissionResponse(
            Long transmissionId,
            Long dossierId,
            String nomDossier,
            String departementSource,
            String departementDestination,
            String utilisateur,
            LocalDateTime dateTransmission,
            String commentaire) {

        this.transmissionId = transmissionId;
        this.dossierId = dossierId;
        this.nomDossier = nomDossier;
        this.departementSource = departementSource;
        this.departementDestination = departementDestination;
        this.utilisateur = utilisateur;
        this.dateTransmission = dateTransmission;
        this.commentaire = commentaire;
    }

    public Long getTransmissionId() {
        return transmissionId;
    }

    public Long getDossierId() {
        return dossierId;
    }

    public String getNomDossier() {
        return nomDossier;
    }

    public String getDepartementSource() {
        return departementSource;
    }

    public String getDepartementDestination() {
        return departementDestination;
    }

    public String getUtilisateur() {
        return utilisateur;
    }

    public LocalDateTime getDateTransmission() {
        return dateTransmission;
    }

    public String getCommentaire() {
        return commentaire;
    }
}
