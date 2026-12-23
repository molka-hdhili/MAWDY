
package tn.mawdy.mawdybackend.controller;

import tn.mawdy.mawdybackend.dto.HistoriqueTransmissionResponse;
import tn.mawdy.mawdybackend.entity.Departement;
import tn.mawdy.mawdybackend.entity.Dossier;
import tn.mawdy.mawdybackend.entity.HistoriqueTransmission;
import tn.mawdy.mawdybackend.entity.Utilisateur;

import tn.mawdy.mawdybackend.repository.DepartementRepository;
import tn.mawdy.mawdybackend.repository.DossierRepository;
import tn.mawdy.mawdybackend.repository.HistoriqueTransmissionRepository;
import tn.mawdy.mawdybackend.repository.UtilisateurRepository;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.security.Principal;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/transmissions")
public class HistoriqueTransmissionController {

    private static final Long ROLE_ADMIN = 1L;
    private static final Long ROLE_RESPONSABLE = 2L;
    private static final Long ROLE_EMPLOYE = 3L;
    private static final Long ROLE_FINANCE = 4L;

    private static final Long DEPT_RECEPTION = 15L;
    private static final Long DEPT_FINANCE = 6L;

    private final HistoriqueTransmissionRepository repository;
    private final DepartementRepository departementRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final DossierRepository dossierRepository;

    public HistoriqueTransmissionController(
            HistoriqueTransmissionRepository repository,
            DepartementRepository departementRepository,
            UtilisateurRepository utilisateurRepository,
            DossierRepository dossierRepository) {

        this.repository = repository;
        this.departementRepository = departementRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.dossierRepository = dossierRepository;
    }

    @GetMapping("/dossier/{dossierId}")
    public List<HistoriqueTransmissionResponse> getHistoriqueParDossier(
            @PathVariable Long dossierId,
            Principal principal) {

        // 1. Verifier l'authentification
        if (principal == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Utilisateur non authentifie."
            );
        }

        // 2. Recuperer l'utilisateur connecte
        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Utilisateur introuvable."
                ));

        if (utilisateur.getActif() == null
                || utilisateur.getActif() != 1) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Compte utilisateur inactif."
            );
        }

        Long roleId = utilisateur.getRoleId();
        Long departementId = utilisateur.getDepartementId();

        // 3. ADMIN ne consulte pas l'historique metier
        if (Objects.equals(roleId, ROLE_ADMIN)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "ADMIN ne peut pas consulter l'historique metier."
            );
        }

        if (departementId == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Aucun departement associe a cet utilisateur."
            );
        }

        // 5. Verifier le role
        boolean estFinance =
                Objects.equals(roleId, ROLE_FINANCE);

        boolean estUtilisateurService =
                Objects.equals(roleId, ROLE_RESPONSABLE)
                        || Objects.equals(roleId, ROLE_EMPLOYE)
                        || Objects.equals(departementId, DEPT_RECEPTION);

        if (estFinance) {

            if (!Objects.equals(departementId, DEPT_FINANCE)) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Le role FINANCE doit appartenir au departement Finance."
                );
            }

        } else if (!estUtilisateurService) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Role non autorise pour consulter l'historique."
            );
        }

        // 6. Recuperer le dossier
        Dossier dossier = dossierRepository.findById(dossierId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Dossier introuvable : " + dossierId
                ));

        List<HistoriqueTransmission> historique =
                repository.findByDossierIdOrderByDateTransmissionDesc(
                        dossierId
                );

        boolean aParticipe = historique.stream()
                .anyMatch(t -> Objects.equals(t.getDepartementSourceId(), departementId)
                        || Objects.equals(t.getDepartementDestinationId(), departementId));

        boolean consultationReceptionAutorisee =
                Objects.equals(departementId, DEPT_RECEPTION)
                        && Objects.equals(dossier.getCreePar(), utilisateur.getUtilisateurId())
                        && (Objects.equals(dossier.getDepartementActuelId(), DEPT_RECEPTION) || aParticipe);

        boolean consultationDepartementAutorisee =
                !Objects.equals(departementId, DEPT_RECEPTION)
                        && (Objects.equals(dossier.getDepartementActuelId(), departementId) || aParticipe);

        if (!consultationReceptionAutorisee && !consultationDepartementAutorisee) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Ce dossier ne concerne pas votre departement."
            );
        }

        return historique.stream()
                .map(transmission -> {

                    Departement source = departementRepository
                            .findById(transmission.getDepartementSourceId())
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Departement source introuvable."
                            ));

                    Departement destination = departementRepository
                            .findById(
                                    transmission.getDepartementDestinationId()
                            )
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Departement destination introuvable."
                            ));

                    Utilisateur auteur = utilisateurRepository
                            .findById(transmission.getUtilisateurId())
                            .orElseThrow(() -> new ResponseStatusException(
                                    HttpStatus.NOT_FOUND,
                                    "Utilisateur introuvable."
                            ));

                    return new HistoriqueTransmissionResponse(
                            transmission.getTransmissionId(),
                            transmission.getDossierId(),
                            dossier.getNomDossier(),
                            source.getNom(),
                            destination.getNom(),
                            auteur.getPrenom() + " " + auteur.getNom(),
                            transmission.getDateTransmission(),
                            transmission.getCommentaire()
                    );

                })
                .toList();
    }
}
