package tn.mawdy.mawdybackend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO pour le dashboard « Factures traitées » d'un employé.
 */
public class FactureTraiteeResponse {

    private Long historiqueId;
    private Long dossierId;
    private String nomDossier;
    private String description;

    private Long documentId;
    private String numeroFacture;
    private String fournisseur;
    private BigDecimal montant;
    private String devise;
    private LocalDate dateFacture;

    private LocalDateTime datePriseEnCharge;
    private LocalDateTime dateTraitement;

    private Long departementTraitementId;
    private String departementTraitement;

    private String action;
    private String details;

    private Long statutResultantId;
    private String statutResultant;

    private Long departementDestinataireId;
    private String departementDestinataire;

    private Long departementActuelId;
    private String departementActuel;
    private Long statutActuelId;
    private String statutActuel;

    public FactureTraiteeResponse() {
    }

    public Long getHistoriqueId() { return historiqueId; }
    public void setHistoriqueId(Long historiqueId) { this.historiqueId = historiqueId; }

    public Long getDossierId() { return dossierId; }
    public void setDossierId(Long dossierId) { this.dossierId = dossierId; }

    public String getNomDossier() { return nomDossier; }
    public void setNomDossier(String nomDossier) { this.nomDossier = nomDossier; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Long getDocumentId() { return documentId; }
    public void setDocumentId(Long documentId) { this.documentId = documentId; }

    public String getNumeroFacture() { return numeroFacture; }
    public void setNumeroFacture(String numeroFacture) { this.numeroFacture = numeroFacture; }

    public String getFournisseur() { return fournisseur; }
    public void setFournisseur(String fournisseur) { this.fournisseur = fournisseur; }

    public BigDecimal getMontant() { return montant; }
    public void setMontant(BigDecimal montant) { this.montant = montant; }

    public String getDevise() { return devise; }
    public void setDevise(String devise) { this.devise = devise; }

    public LocalDate getDateFacture() { return dateFacture; }
    public void setDateFacture(LocalDate dateFacture) { this.dateFacture = dateFacture; }

    public LocalDateTime getDatePriseEnCharge() { return datePriseEnCharge; }
    public void setDatePriseEnCharge(LocalDateTime datePriseEnCharge) { this.datePriseEnCharge = datePriseEnCharge; }

    public LocalDateTime getDateTraitement() { return dateTraitement; }
    public void setDateTraitement(LocalDateTime dateTraitement) { this.dateTraitement = dateTraitement; }

    public Long getDepartementTraitementId() { return departementTraitementId; }
    public void setDepartementTraitementId(Long departementTraitementId) { this.departementTraitementId = departementTraitementId; }

    public String getDepartementTraitement() { return departementTraitement; }
    public void setDepartementTraitement(String departementTraitement) { this.departementTraitement = departementTraitement; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }

    public Long getStatutResultantId() { return statutResultantId; }
    public void setStatutResultantId(Long statutResultantId) { this.statutResultantId = statutResultantId; }

    public String getStatutResultant() { return statutResultant; }
    public void setStatutResultant(String statutResultant) { this.statutResultant = statutResultant; }

    public Long getDepartementDestinataireId() { return departementDestinataireId; }
    public void setDepartementDestinataireId(Long departementDestinataireId) { this.departementDestinataireId = departementDestinataireId; }

    public String getDepartementDestinataire() { return departementDestinataire; }
    public void setDepartementDestinataire(String departementDestinataire) { this.departementDestinataire = departementDestinataire; }

    public Long getDepartementActuelId() { return departementActuelId; }
    public void setDepartementActuelId(Long departementActuelId) { this.departementActuelId = departementActuelId; }

    public String getDepartementActuel() { return departementActuel; }
    public void setDepartementActuel(String departementActuel) { this.departementActuel = departementActuel; }

    public Long getStatutActuelId() { return statutActuelId; }
    public void setStatutActuelId(Long statutActuelId) { this.statutActuelId = statutActuelId; }

    public String getStatutActuel() { return statutActuel; }
    public void setStatutActuel(String statutActuel) { this.statutActuel = statutActuel; }
}
