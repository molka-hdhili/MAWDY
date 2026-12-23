package tn.mawdy.mawdybackend.dto;

public class UtilisateurResponse {
    private Long utilisateurId;
    private String nom;
    private String prenom;
    private String email;
    private Long roleId;
    private String roleName;
    private Long departementId;
    private String departementName;
    private String fonctionFinance;

    public UtilisateurResponse() {}

    public UtilisateurResponse(Long utilisateurId, String nom, String prenom, String email,
                               Long roleId, String roleName, Long departementId, String departementName) {
        this(utilisateurId, nom, prenom, email, roleId, roleName, departementId, departementName, null);
    }

    public UtilisateurResponse(Long utilisateurId, String nom, String prenom, String email,
                               Long roleId, String roleName, Long departementId, String departementName,
                               String fonctionFinance) {
        this.utilisateurId = utilisateurId;
        this.nom = nom;
        this.prenom = prenom;
        this.email = email;
        this.roleId = roleId;
        this.roleName = roleName;
        this.departementId = departementId;
        this.departementName = departementName;
        this.fonctionFinance = fonctionFinance;
    }

    // Getters and Setters
    public Long getUtilisateurId() { return utilisateurId; }
    public void setUtilisateurId(Long utilisateurId) { this.utilisateurId = utilisateurId; }
    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getPrenom() { return prenom; }
    public void setPrenom(String prenom) { this.prenom = prenom; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public Long getRoleId() { return roleId; }
    public void setRoleId(Long roleId) { this.roleId = roleId; }
    public String getRoleName() { return roleName; }
    public void setRoleName(String roleName) { this.roleName = roleName; }
    public Long getDepartementId() { return departementId; }
    public void setDepartementId(Long departementId) { this.departementId = departementId; }
    public String getDepartementName() { return departementName; }
    public void setDepartementName(String departementName) { this.departementName = departementName; }
    public String getFonctionFinance() { return fonctionFinance; }
    public void setFonctionFinance(String fonctionFinance) { this.fonctionFinance = fonctionFinance; }
}
