
package tn.mawdy.mawdybackend.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "UTILISATEUR")
public class Utilisateur {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "UTILISATEUR_ID")
    private Long utilisateurId;

    @Column(name = "NOM", nullable = false)
    private String nom;

    @Column(name = "PRENOM", nullable = false)
    private String prenom;

    @Column(name = "EMAIL", nullable = false)
    private String email;

    @Column(name = "MOT_DE_PASSE_HASH", nullable = false)
    private String motDePasseHash;

    @Column(name = "ACTIF", nullable = false)
    private Integer actif;

    @Column(name = "DEPARTEMENT_ID", nullable = false)    private Long departementId;

    @Column(name = "ROLE_ID", nullable = false)
    private Long roleId;

    @Column(name = "FONCTION_FINANCE", length = 30)
    private String fonctionFinance;

    @Column(name = "DATE_CREATION", nullable = false)
    private LocalDateTime dateCreation;

    public Utilisateur() {
    }

    public Long getUtilisateurId() {
        return utilisateurId;
    }

    public void setUtilisateurId(Long utilisateurId) {
        this.utilisateurId = utilisateurId;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMotDePasseHash() {
        return motDePasseHash;
    }

    public void setMotDePasseHash(String motDePasseHash) {
        this.motDePasseHash = motDePasseHash;
    }

    public Integer getActif() {
        return actif;
    }

    public void setActif(Integer actif) {
        this.actif = actif;
    }

    public Long getDepartementId() {
        return departementId;
    }

    public void setDepartementId(Long departementId) {
        this.departementId = departementId;
    }

    public Long getRoleId() {
        return roleId;
    }

    public void setRoleId(Long roleId) {
        this.roleId = roleId;
    }

    public String getFonctionFinance() {
        return fonctionFinance;
    }

    public void setFonctionFinance(String fonctionFinance) {
        this.fonctionFinance = fonctionFinance;
    }

    public LocalDateTime getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDateTime dateCreation) {
        this.dateCreation = dateCreation;
    }

    @PrePersist
    public void prePersist() {
        if (dateCreation == null) {
            dateCreation = LocalDateTime.now();
        }

        if (actif == null) {
            actif = 1;
        }
    }
}
