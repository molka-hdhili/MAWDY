package tn.mawdy.mawdybackend.dto;

import java.time.LocalDateTime;

/**
 * Représentation enrichie d'une activité dans le journal d'audit global.
 */
public class HistoriqueGlobalResponse {

    private Long id;
    private String sourceType;
    private Long documentId;
    private Long dossierId;
    private String nomDossier;
    private String numeroFacture;
    private String fournisseur;
    private Long utilisateurId;
    private String utilisateurNom;
    private String utilisateurRole;
    private Long serviceId;
    private String serviceNom;
    private String action;
    private String actionLabel;
    private Long ancienStatutId;
    private String ancienStatut;
    private Long nouveauStatutId;
    private String nouveauStatut;
    private String departementSource;
    private String departementDestination;
    private String details;
    private LocalDateTime dateAction;

    public HistoriqueGlobalResponse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSourceType() {
        return sourceType;
    }

    public void setSourceType(String sourceType) {
        this.sourceType = sourceType;
    }

    public Long getDocumentId() {
        return documentId;
    }

    public void setDocumentId(Long documentId) {
        this.documentId = documentId;
    }

    public Long getDossierId() {
        return dossierId;
    }

    public void setDossierId(Long dossierId) {
        this.dossierId = dossierId;
    }

    public String getNomDossier() {
        return nomDossier;
    }

    public void setNomDossier(String nomDossier) {
        this.nomDossier = nomDossier;
    }

    public String getNumeroFacture() {
        return numeroFacture;
    }

    public void setNumeroFacture(String numeroFacture) {
        this.numeroFacture = numeroFacture;
    }

    public String getFournisseur() {
        return fournisseur;
    }

    public void setFournisseur(String fournisseur) {
        this.fournisseur = fournisseur;
    }

    public Long getUtilisateurId() {
        return utilisateurId;
    }

    public void setUtilisateurId(Long utilisateurId) {
        this.utilisateurId = utilisateurId;
    }

    public String getUtilisateurNom() {
        return utilisateurNom;
    }

    public void setUtilisateurNom(String utilisateurNom) {
        this.utilisateurNom = utilisateurNom;
    }

    public String getUtilisateurRole() {
        return utilisateurRole;
    }

    public void setUtilisateurRole(String utilisateurRole) {
        this.utilisateurRole = utilisateurRole;
    }

    public Long getServiceId() {
        return serviceId;
    }

    public void setServiceId(Long serviceId) {
        this.serviceId = serviceId;
    }

    public String getServiceNom() {
        return serviceNom;
    }

    public void setServiceNom(String serviceNom) {
        this.serviceNom = serviceNom;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getActionLabel() {
        return actionLabel;
    }

    public void setActionLabel(String actionLabel) {
        this.actionLabel = actionLabel;
    }

    public Long getAncienStatutId() {
        return ancienStatutId;
    }

    public void setAncienStatutId(Long ancienStatutId) {
        this.ancienStatutId = ancienStatutId;
    }

    public String getAncienStatut() {
        return ancienStatut;
    }

    public void setAncienStatut(String ancienStatut) {
        this.ancienStatut = ancienStatut;
    }

    public Long getNouveauStatutId() {
        return nouveauStatutId;
    }

    public void setNouveauStatutId(Long nouveauStatutId) {
        this.nouveauStatutId = nouveauStatutId;
    }

    public String getNouveauStatut() {
        return nouveauStatut;
    }

    public void setNouveauStatut(String nouveauStatut) {
        this.nouveauStatut = nouveauStatut;
    }

    public String getDepartementSource() {
        return departementSource;
    }

    public void setDepartementSource(String departementSource) {
        this.departementSource = departementSource;
    }

    public String getDepartementDestination() {
        return departementDestination;
    }

    public void setDepartementDestination(String departementDestination) {
        this.departementDestination = departementDestination;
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
