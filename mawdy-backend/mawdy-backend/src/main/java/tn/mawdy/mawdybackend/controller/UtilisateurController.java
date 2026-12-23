
package tn.mawdy.mawdybackend.controller;

import java.security.Principal;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import tn.mawdy.mawdybackend.dto.ChangePasswordRequest;
import tn.mawdy.mawdybackend.dto.CreateUtilisateurRequest;
import tn.mawdy.mawdybackend.dto.UpdateUtilisateurRequest;
import tn.mawdy.mawdybackend.dto.UtilisateurResponse;

import tn.mawdy.mawdybackend.entity.Departement;
import tn.mawdy.mawdybackend.entity.Role;
import tn.mawdy.mawdybackend.entity.Utilisateur;

import tn.mawdy.mawdybackend.repository.DepartementRepository;
import tn.mawdy.mawdybackend.repository.RoleRepository;
import tn.mawdy.mawdybackend.repository.UtilisateurRepository;

@RestController
@RequestMapping("/api/utilisateurs")
public class UtilisateurController {

    private static final Long DEPT_FINANCE = 6L;
    private static final Long ROLE_FINANCE = 4L;

    private final UtilisateurRepository utilisateurRepository;
    private final RoleRepository roleRepository;
    private final DepartementRepository departementRepository;
    private final PasswordEncoder passwordEncoder;

    public UtilisateurController(
            UtilisateurRepository utilisateurRepository,
            RoleRepository roleRepository,
            DepartementRepository departementRepository,
            PasswordEncoder passwordEncoder) {

        this.utilisateurRepository = utilisateurRepository;
        this.roleRepository = roleRepository;
        this.departementRepository = departementRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // =====================================================
    // UTILISATEUR CONNECTE
    // =====================================================

    @GetMapping("/me")
    public UtilisateurResponse getCurrentUser(Principal principal) {

        if (principal == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Utilisateur non authentifié."
            );
        }

        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilisateur introuvable."
                ));

        return toResponse(utilisateur);
    }

    // =====================================================
    // ADMIN : CONSULTER TOUS LES UTILISATEURS
    // =====================================================

    @GetMapping
    public List<UtilisateurResponse> getAllUtilisateurs() {

        return utilisateurRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // =====================================================
    // ADMIN : CONSULTER UN UTILISATEUR
    // =====================================================

    @GetMapping("/{id}")
    public UtilisateurResponse getUtilisateurById(@PathVariable Long id) {

        Utilisateur utilisateur = getUtilisateur(id);

        return toResponse(utilisateur);
    }

    // =====================================================
    // ADMIN : CREER UN UTILISATEUR
    // =====================================================

    @PostMapping
    @Transactional
    public UtilisateurResponse createUtilisateur(
            @Valid @RequestBody CreateUtilisateurRequest request) {

        String email = request.getEmail().trim();

        if (utilisateurRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cette adresse email est déjà utilisée."
            );
        }

        Role role = getRole(request.getRoleId());
        Departement departement = getDepartement(request.getDepartementId());

        if (departement.getActif() == null || departement.getActif() != 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Impossible d'affecter un utilisateur à un département inactif."
            );
        }

        Utilisateur utilisateur = new Utilisateur();

        utilisateur.setNom(request.getNom().trim());
        utilisateur.setPrenom(request.getPrenom().trim());
        utilisateur.setEmail(email);
        utilisateur.setMotDePasseHash(
                passwordEncoder.encode(request.getMotDePasse())
        );
        utilisateur.setRoleId(role.getRoleId());
        utilisateur.setDepartementId(departement.getDepartementId());
        utilisateur.setFonctionFinance(validerEtNormaliserFonctionFinance(
                role.getRoleId(),
                departement.getDepartementId(),
                request.getFonctionFinance()
        ));
        utilisateur.setActif(1);

        // L'ID et la date de création sont générés automatiquement.

        Utilisateur saved = utilisateurRepository.save(utilisateur);

        return toResponse(saved);
    }

    // =====================================================
    // ADMIN : MODIFIER UN UTILISATEUR
    // =====================================================

    @PutMapping("/{id}")
    @Transactional
    public UtilisateurResponse updateUtilisateur(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUtilisateurRequest request,
            Principal principal) {

        Utilisateur utilisateur = getUtilisateur(id);

        if (utilisateur.getEmail().equalsIgnoreCase(principal.getName())
                && !utilisateur.getRoleId().equals(request.getRoleId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Vous ne pouvez pas modifier votre propre rôle."
            );
        }

        String email = request.getEmail().trim();

        utilisateurRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getUtilisateurId().equals(id))
                .ifPresent(existing -> {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Cette adresse email est déjà utilisée."
                    );
                });

        Role role = getRole(request.getRoleId());
        Departement departement = getDepartement(request.getDepartementId());

        if (departement.getActif() == null || departement.getActif() != 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Impossible d'affecter un utilisateur à un département inactif."
            );
        }

        utilisateur.setNom(request.getNom().trim());
        utilisateur.setPrenom(request.getPrenom().trim());
        utilisateur.setEmail(email);
        utilisateur.setRoleId(role.getRoleId());
        utilisateur.setDepartementId(departement.getDepartementId());
        utilisateur.setFonctionFinance(validerEtNormaliserFonctionFinance(
                role.getRoleId(),
                departement.getDepartementId(),
                request.getFonctionFinance()
        ));

        return toResponse(utilisateurRepository.save(utilisateur));
    }

    // =====================================================
    // ADMIN : MODIFIER LE MOT DE PASSE
    // =====================================================

    @PatchMapping("/{id}/mot-de-passe")
    @Transactional
    public UtilisateurResponse changePassword(
            @PathVariable Long id,
            @Valid @RequestBody ChangePasswordRequest request) {

        Utilisateur utilisateur = getUtilisateur(id);

        utilisateur.setMotDePasseHash(
                passwordEncoder.encode(request.getNouveauMotDePasse())
        );

        return toResponse(utilisateurRepository.save(utilisateur));
    }

    // =====================================================
    // ADMIN : DESACTIVER UN COMPTE
    // =====================================================

    @PatchMapping("/{id}/desactiver")
    @Transactional
    public UtilisateurResponse deactivateUtilisateur(
            @PathVariable Long id,
            Principal principal) {

        Utilisateur utilisateur = getUtilisateur(id);

        if (utilisateur.getEmail().equalsIgnoreCase(principal.getName())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Vous ne pouvez pas désactiver votre propre compte."
            );
        }

        if (utilisateur.getActif() != null && utilisateur.getActif() == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ce compte est déjà désactivé."
            );
        }

        utilisateur.setActif(0);

        return toResponse(utilisateurRepository.save(utilisateur));
    }

    // =====================================================
    // METHODES UTILITAIRES
    // =====================================================

    private Utilisateur getUtilisateur(Long id) {

        return utilisateurRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utilisateur introuvable."
                ));
    }

    private Role getRole(Long id) {

        return roleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Rôle introuvable."
                ));
    }

    private Departement getDepartement(Long id) {

        return departementRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Département introuvable."
                ));
    }

    private UtilisateurResponse toResponse(Utilisateur utilisateur) {

        Role role = getRole(utilisateur.getRoleId());

        String departementName = null;

        if (utilisateur.getDepartementId() != null) {

            Departement departement = departementRepository
                    .findById(utilisateur.getDepartementId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.INTERNAL_SERVER_ERROR,
                            "Département de l'utilisateur introuvable."
                    ));

            departementName = departement.getNom();
        }

        return new UtilisateurResponse(
                utilisateur.getUtilisateurId(),
                utilisateur.getNom(),
                utilisateur.getPrenom(),
                utilisateur.getEmail(),
                utilisateur.getRoleId(),
                role.getNom(),
                utilisateur.getDepartementId(),
                departementName,
                utilisateur.getFonctionFinance()
        );
    }

    private String validerEtNormaliserFonctionFinance(Long roleId, Long departementId, String fonctionFinance) {
        if (DEPT_FINANCE.equals(departementId)) {
            if (!ROLE_FINANCE.equals(roleId)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Un utilisateur du dÃ©partement Finance doit avoir le rÃ´le FINANCE.");
            }
            if (fonctionFinance == null || fonctionFinance.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "La fonction Finance est obligatoire pour le dÃ©partement Finance (CONTROLLER ou SM).");
            }
            String normalisee = fonctionFinance.trim().toUpperCase(java.util.Locale.ROOT);
            if (!"CONTROLLER".equals(normalisee)
                    && !"PAYMENT_OFFICER".equals(normalisee)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Valeurs autorisÃ©es pour la fonction Finance : CONTROLLER ou PAYMENT_OFFICER.");
            }
            return normalisee;
        } else {
            if (fonctionFinance != null && !fonctionFinance.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Un utilisateur d'un autre dÃ©partement ne doit pas avoir de fonction Finance.");
            }
            return null;
        }
    }
}
