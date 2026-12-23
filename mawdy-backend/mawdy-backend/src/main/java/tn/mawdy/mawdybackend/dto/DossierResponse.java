package tn.mawdy.mawdybackend.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO de réponse enrichi pour un dossier.
 * Inclut les IDs des départements (pour le frontend) et les noms lisibles.
 */
public class DossierResponse {

    private Long dossierId;
    private String nomDossier;
    private String description;
    private Long departementOrigineId;
    private String departementOrigine;
    private Long departementActuelId;
    private String departementActuel;
    private Long creePar;
    private String nomCreateur;
    private LocalDateTime dateCreation;
    private String statut;
    private String archive;
    private String typeRelation;
    private String parcoursJson;
    private Integer etapeActuelle;

    // Champs enrichis pour les dashboards (facture, prise en charge, suivi)
    private Long documentId;
    private String numeroFacture;
    private String fournisseur;
    private BigDecimal montant;
    private String devise;
    private LocalDate dateFacture;
    private LocalDateTime dateArrivee;
    private LocalDateTime dateEntreeDepartement;
    private Long statutId;
    private Long priseEnChargePar;
    private String nomPriseEnChargePar;
    private LocalDateTime datePriseEnCharge;
    private Long departementEmetteurId;
    private String departementEmetteur;
    private String derniereAction;
    private String derniereActionDetails;
    private LocalDateTime derniereActionDate;
    private String dernierActeurNom;

    public DossierResponse() {}

    public DossierResponse(
            Long dossierId,
            String nomDossier,
            String description,
            Long departementOrigineId,
            String departementOrigine,
            Long departementActuelId,
            String departementActuel,
            Long creePar,
            String nomCreateur,
            LocalDateTime dateCreation,
            String statut,
            String archive,
            String typeRelation,
            String parcoursJson,
            Integer etapeActuelle) {

        this.dossierId = dossierId;
        this.nomDossier = nomDossier;
        this.description = description;
        this.departementOrigineId = departementOrigineId;
        this.departementOrigine = departementOrigine;
        this.departementActuelId = departementActuelId;
        this.departementActuel = departementActuel;
        this.creePar = creePar;
        this.nomCreateur = nomCreateur;
        this.dateCreation = dateCreation;
        this.statut = statut;
        this.archive = archive;
        this.typeRelation = typeRelation;
        this.parcoursJson = parcoursJson;
        this.etapeActuelle = etapeActuelle;
    }

    // Compatibilité avec l'ancien constructeur à 10 params
    public DossierResponse(
            Long dossierId,
            String nomDossier,
            String description,
            String departementOrigine,
            String departementActuel,
            String creePar,
            LocalDateTime dateCreation,
            String statut,
            String archive,
            String typeRelation) {

        this.dossierId = dossierId;
        this.nomDossier = nomDossier;
        this.description = description;
        this.departementOrigine = departementOrigine;
        this.departementActuel = departementActuel;
        this.nomCreateur = creePar;
        this.dateCreation = dateCreation;
        this.statut = statut;
        this.archive = archive;
        this.typeRelation = typeRelation;
    }

    public Long getDossierId() { return dossierId; }
    public void setDossierId(Long dossierId) { this.dossierId = dossierId; }

    public String getNomDossier() { return nomDossier; }
    public void setNomDossier(String nomDossier) { this.nomDossier = nomDossier; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Long getDepartementOrigineId() { return departementOrigineId; }
    public void setDepartementOrigineId(Long departementOrigineId) { this.departementOrigineId = departementOrigineId; }

    public String getDepartementOrigine() { return departementOrigine; }
    public void setDepartementOrigine(String departementOrigine) { this.departementOrigine = departementOrigine; }

    public Long getDepartementActuelId() { return departementActuelId; }
    public void setDepartementActuelId(Long departementActuelId) { this.departementActuelId = departementActuelId; }

    public String getDepartementActuel() { return departementActuel; }
    public void setDepartementActuel(String departementActuel) { this.departementActuel = departementActuel; }

    public Long getCreePar() { return creePar; }
    public void setCreePar(Long creePar) { this.creePar = creePar; }

    public String getNomCreateur() { return nomCreateur; }
    public void setNomCreateur(String nomCreateur) { this.nomCreateur = nomCreateur; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public String getArchive() { return archive; }
    public void setArchive(String archive) { this.archive = archive; }

    public String getTypeRelation() { return typeRelation; }
    public void setTypeRelation(String typeRelation) { this.typeRelation = typeRelation; }

    public String getParcoursJson() { return parcoursJson; }
    public void setParcoursJson(String parcoursJson) { this.parcoursJson = parcoursJson; }

    public Integer getEtapeActuelle() { return etapeActuelle; }
    public void setEtapeActuelle(Integer etapeActuelle) { this.etapeActuelle = etapeActuelle; }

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

    public LocalDateTime getDateArrivee() { return dateArrivee; }
    public void setDateArrivee(LocalDateTime dateArrivee) { this.dateArrivee = dateArrivee; }

    public LocalDateTime getDateEntreeDepartement() { return dateEntreeDepartement; }
    public void setDateEntreeDepartement(LocalDateTime dateEntreeDepartement) { this.dateEntreeDepartement = dateEntreeDepartement; }

    public Long getStatutId() { return statutId; }
    public void setStatutId(Long statutId) { this.statutId = statutId; }

    public Long getPriseEnChargePar() { return priseEnChargePar; }
    public void setPriseEnChargePar(Long priseEnChargePar) { this.priseEnChargePar = priseEnChargePar; }

    public String getNomPriseEnChargePar() { return nomPriseEnChargePar; }
    public void setNomPriseEnChargePar(String nomPriseEnChargePar) { this.nomPriseEnChargePar = nomPriseEnChargePar; }

    public LocalDateTime getDatePriseEnCharge() { return datePriseEnCharge; }
    public void setDatePriseEnCharge(LocalDateTime datePriseEnCharge) { this.datePriseEnCharge = datePriseEnCharge; }

    public Long getDepartementEmetteurId() { return departementEmetteurId; }
    public void setDepartementEmetteurId(Long departementEmetteurId) { this.departementEmetteurId = departementEmetteurId; }

    public String getDepartementEmetteur() { return departementEmetteur; }
    public void setDepartementEmetteur(String departementEmetteur) { this.departementEmetteur = departementEmetteur; }

    public String getDerniereAction() { return derniereAction; }
    public void setDerniereAction(String derniereAction) { this.derniereAction = derniereAction; }

    public String getDerniereActionDetails() { return derniereActionDetails; }
    public void setDerniereActionDetails(String derniereActionDetails) { this.derniereActionDetails = derniereActionDetails; }

    public LocalDateTime getDerniereActionDate() { return derniereActionDate; }
    public void setDerniereActionDate(LocalDateTime derniereActionDate) { this.derniereActionDate = derniereActionDate; }

    public String getDernierActeurNom() { return dernierActeurNom; }
    public void setDernierActeurNom(String dernierActeurNom) { this.dernierActeurNom = dernierActeurNom; }
}
