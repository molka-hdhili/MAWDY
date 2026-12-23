package tn.mawdy.mawdybackend.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "DOCUMENT")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "DOCUMENT_ID")
    private Long documentId;
    @Column(name = "DATE_ENTREE_DEPARTEMENT")
    private LocalDateTime dateEntreeDepartement;
    @Column(name = "REFERENCE_DOCUMENT", nullable = false)
    private String referenceDocument;

    @Column(name = "TYPE_DOCUMENT", nullable = false)
    private String typeDocument;

    @Column(name = "OBJET", nullable = false)
    private String objet;

    @Column(name = "DATE_ARRIVEE", nullable = false)
    private LocalDateTime dateArrivee;

    @Column(name = "DATE_SORTIE")
    private LocalDateTime dateSortie;

    @Column(name = "STATUT_ID", nullable = false)
    private Long statutId;

    @Column(name = "DEPARTEMENT_ORIGINE_ID")
    private Long departementOrigineId;

    @Column(name = "DEPARTEMENT_ACTUEL_ID")
    private Long departementActuelId;

    @Column(name = "CREE_PAR", nullable = false)
    private Long creePar;

    @Column(name = "ARCHIVE", nullable = false)
    private Integer archive;

    @Column(name = "DOSSIER_ID")
    private Long dossierId;

    @Column(name = "FOURNISSEUR")
    private String fournisseur;

    @Column(name = "NUMERO_FACTURE")
    private String numeroFacture;

    @Column(name = "MONTANT")
    private BigDecimal montant;

    @Column(name = "DEVISE")
    private String devise;

    @Column(name = "DATE_FACTURE")
    private LocalDate dateFacture;

    @Column(name = "DATE_ECHEANCE")
    private LocalDate dateEcheance;

    @Column(name = "VALIDE")
    private String valide;

    @Column(name = "DATE_PAIEMENT")
    private LocalDate datePaiement;

    @Column(name = "REFERENCE_VIREMENT")
    private String referenceVirement;

    @Column(name = "EXPEDITEUR")
    private String expediteur;

    @Column(name = "TYPE_COURRIER")
    private String typeCourrier;

    @Column(name = "DESTINATAIRE_ID")
    private Long destinataireId;

    @Column(name = "DATE_COURRIER")
    private LocalDate dateCourrier;

    @Column(name = "NUMERO_COURRIER")
    private String numeroCourrier;

    @Column(name = "TYPE_FACTURE_ID")
    private Long typeFactureId;

    @Column(name = "PRISE_EN_CHARGE_PAR")
    private Long priseEnChargePar;

    @Column(name = "DATE_PRISE_EN_CHARGE")
    private LocalDateTime datePriseEnCharge;

    @Version
    @Column(name = "VERSION")
    private Long version;

    public Document() {
    }

    public Long getDocumentId() {
        return documentId;
    }

    public void setDocumentId(Long documentId) {
        this.documentId = documentId;
    }

    public String getReferenceDocument() {
        return referenceDocument;
    }

    public void setReferenceDocument(String referenceDocument) {
        this.referenceDocument = referenceDocument;
    }

    public String getTypeDocument() {
        return typeDocument;
    }

    public void setTypeDocument(String typeDocument) {
        this.typeDocument = typeDocument;
    }

    public String getObjet() {
        return objet;
    }

    public void setObjet(String objet) {
        this.objet = objet;
    }

    public LocalDateTime getDateArrivee() {
        return dateArrivee;
    }

    public void setDateArrivee(LocalDateTime dateArrivee) {
        this.dateArrivee = dateArrivee;
    }

    public LocalDateTime getDateSortie() {
        return dateSortie;
    }

    public void setDateSortie(LocalDateTime dateSortie) {
        this.dateSortie = dateSortie;
    }

    public Long getStatutId() {
        return statutId;
    }

    public void setStatutId(Long statutId) {
        this.statutId = statutId;
    }

    public Long getDepartementOrigineId() {
        return departementOrigineId;
    }

    public void setDepartementOrigineId(Long departementOrigineId) {
        this.departementOrigineId = departementOrigineId;
    }

    public Long getDepartementActuelId() {
        return departementActuelId;
    }

    public void setDepartementActuelId(Long departementActuelId) {
        this.departementActuelId = departementActuelId;
    }

    public Long getCreePar() {
        return creePar;
    }

    public void setCreePar(Long creePar) {
        this.creePar = creePar;
    }

    public Integer getArchive() {
        return archive;
    }

    public void setArchive(Integer archive) {
        this.archive = archive;
    }

    public Long getDossierId() {
        return dossierId;
    }

    public void setDossierId(Long dossierId) {
        this.dossierId = dossierId;
    }

    public String getFournisseur() {
        return fournisseur;
    }

    public void setFournisseur(String fournisseur) {
        this.fournisseur = fournisseur;
    }

    public String getNumeroFacture() {
        return numeroFacture;
    }

    public void setNumeroFacture(String numeroFacture) {
        this.numeroFacture = numeroFacture;
    }

    public BigDecimal getMontant() {
        return montant;
    }

    public void setMontant(BigDecimal montant) {
        this.montant = montant;
    }

    public String getDevise() {
        return devise;
    }

    public void setDevise(String devise) {
        this.devise = devise;
    }

    public LocalDate getDateFacture() {
        return dateFacture;
    }

    public void setDateFacture(LocalDate dateFacture) {
        this.dateFacture = dateFacture;
    }

    public LocalDate getDateEcheance() {
        return dateEcheance;
    }

    public void setDateEcheance(LocalDate dateEcheance) {
        this.dateEcheance = dateEcheance;
    }

    public String getValide() {
        return valide;
    }

    public void setValide(String valide) {
        this.valide = valide;
    }

    public LocalDate getDatePaiement() {
        return datePaiement;
    }

    public void setDatePaiement(LocalDate datePaiement) {
        this.datePaiement = datePaiement;
    }

    public String getReferenceVirement() {
        return referenceVirement;
    }

    public void setReferenceVirement(String referenceVirement) {
        this.referenceVirement = referenceVirement;
    }

    public String getExpediteur() {
        return expediteur;
    }

    public void setExpediteur(String expediteur) {
        this.expediteur = expediteur;
    }

    public String getTypeCourrier() {
        return typeCourrier;
    }

    public void setTypeCourrier(String typeCourrier) {
        this.typeCourrier = typeCourrier;
    }

    public Long getDestinataireId() {
        return destinataireId;
    }

    public void setDestinataireId(Long destinataireId) {
        this.destinataireId = destinataireId;
    }

    public LocalDate getDateCourrier() {
        return dateCourrier;
    }

    public void setDateCourrier(LocalDate dateCourrier) {
        this.dateCourrier = dateCourrier;
    }

    public String getNumeroCourrier() {
        return numeroCourrier;
    }

    public void setNumeroCourrier(String numeroCourrier) {
        this.numeroCourrier = numeroCourrier;
    }

    public Long getTypeFactureId() {
        return typeFactureId;
    }

    public void setTypeFactureId(Long typeFactureId) {
        this.typeFactureId = typeFactureId;
    }
    public LocalDateTime getDateEntreeDepartement() {
        return dateEntreeDepartement;
    }

    public void setDateEntreeDepartement(LocalDateTime dateEntreeDepartement) {
        this.dateEntreeDepartement = dateEntreeDepartement;
    }

    public Long getPriseEnChargePar() {
        return priseEnChargePar;
    }

    public void setPriseEnChargePar(Long priseEnChargePar) {
        this.priseEnChargePar = priseEnChargePar;
    }

    public LocalDateTime getDatePriseEnCharge() {
        return datePriseEnCharge;
    }

    public void setDatePriseEnCharge(LocalDateTime datePriseEnCharge) {
        this.datePriseEnCharge = datePriseEnCharge;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }
}
