package tn.mawdy.mawdybackend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "DOSSIER")
public class Dossier {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "DOSSIER_ID")
    private Long dossierId;

    @Column(name = "NOM_DOSSIER", nullable = false)
    private String nomDossier;

    @Column(name = "DESCRIPTION")
    private String description;

    @Column(name = "DEPARTEMENT_ORIGINE_ID", nullable = false)
    private Long departementOrigineId;

    @Column(name = "DEPARTEMENT_ACTUEL_ID", nullable = false)
    private Long departementActuelId;

    @Column(name = "CREE_PAR", nullable = false)
    private Long creePar;

    @Column(name = "DATE_CREATION")
    private LocalDateTime dateCreation;

    @Column(name = "STATUT", nullable = false)
    private String statut;

    @Column(name = "ARCHIVE", nullable = false)
    private String archive;

    /**
     * Parcours du dossier sous forme JSON.
     * Exemple : [2, 1, 3, 6] signifie : Services généraux → Juridique → Opérations → Finance.
     * Défini par Services généraux lors de la première transmission.
     */
    @Column(name = "PARCOURS_JSON", length = 1000)
    private String parcoursJson;

    /**
     * Index de l'étape actuelle dans le parcours (0 = pas encore défini).
     * Incrémenté à chaque validation réussie.
     */
    @Column(name = "ETAPE_ACTUELLE")
    private Integer etapeActuelle = 0;

    public Dossier() {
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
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

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    public String getStatut() {
        return statut;
    }

    public void setStatut(String statut) {
        this.statut = statut;
    }

    public String getArchive() {
        return archive;
    }

    public void setArchive(String archive) {
        this.archive = archive;
    }

    public String getParcoursJson() {
        return parcoursJson;
    }

    public void setParcoursJson(String parcoursJson) {
        this.parcoursJson = parcoursJson;
    }

    public Integer getEtapeActuelle() {
        return etapeActuelle;
    }

    public void setEtapeActuelle(Integer etapeActuelle) {
        this.etapeActuelle = etapeActuelle;
    }
}
