package tn.mawdy.mawdybackend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "HISTORIQUE_DOCUMENT")
public class HistoriqueDocument {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "HISTORIQUE_ID")
    private Long historiqueId;

    @Column(name = "DOCUMENT_ID", nullable = false)
    private Long documentId;

    @Column(name = "UTILISATEUR_ID", nullable = false)
    private Long utilisateurId;

    @Column(name = "ANCIEN_STATUT_ID")
    private Long ancienStatutId;

    @Column(name = "NOUVEAU_STATUT_ID")
    private Long nouveauStatutId;

    @Column(name = "ACTION", nullable = false, length = 100)
    private String action;

    @Column(name = "DETAILS", length = 2000)
    private String details;

    @Column(name = "DATE_ACTION", nullable = false)
    private LocalDateTime dateAction;

    @PrePersist
    protected void onCreate() {
        if (dateAction == null) {
            dateAction = LocalDateTime.now();
        }
    }

    public Long getHistoriqueId() {
        return historiqueId;
    }

    public void setHistoriqueId(Long historiqueId) {
        this.historiqueId = historiqueId;
    }

    public Long getDocumentId() {
        return documentId;
    }

    public void setDocumentId(Long documentId) {
        this.documentId = documentId;
    }

    public Long getUtilisateurId() {
        return utilisateurId;
    }

    public void setUtilisateurId(Long utilisateurId) {
        this.utilisateurId = utilisateurId;
    }

    public Long getAncienStatutId() {
        return ancienStatutId;
    }

    public void setAncienStatutId(Long ancienStatutId) {
        this.ancienStatutId = ancienStatutId;
    }

    public Long getNouveauStatutId() {
        return nouveauStatutId;
    }

    public void setNouveauStatutId(Long nouveauStatutId) {
        this.nouveauStatutId = nouveauStatutId;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getDetails() {
        return details;
    }

    public void setDetails(String details) {
        this.details = details;
    }

    public LocalDateTime getDateAction() {
        return dateAction;
    }

    public void setDateAction(LocalDateTime dateAction) {
        this.dateAction = dateAction;
    }
}
