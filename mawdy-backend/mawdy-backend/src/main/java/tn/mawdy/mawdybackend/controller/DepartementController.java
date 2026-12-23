
package tn.mawdy.mawdybackend.controller;

import tn.mawdy.mawdybackend.entity.Departement;
import tn.mawdy.mawdybackend.repository.DepartementRepository;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

@RestController
@RequestMapping("/api/departements")
public class DepartementController {

    private static final Set<Long> DEPARTEMENTS_MASQUES_IDS = Set.of(9L, 10L, 11L, 12L, 13L, 14L);
    private static final Set<String> DEPARTEMENTS_MASQUES_NOMS = Set.of(
            "REMBOURSEMENT MEDICAL",
            "REMBOURSEMENT REMORQUAGE",
            "CARGLASS",
            "COMAR",
            "VEHICULE DE REMPLACEMENT",
            "DOMICILIATION"
    );

    private final DepartementRepository repository;

    public DepartementController(DepartementRepository repository) {
        this.repository = repository;
    }

    // =========================================
    // 1. CONSULTER TOUS LES DEPARTEMENTS
    // =========================================

    @GetMapping
    public List<Departement> getAllDepartements() {
        return repository.findAll().stream()
                .filter(d -> !estDepartementMasque(d))
                .toList();
    }

    private boolean estDepartementMasque(Departement d) {
        if (d == null) return true;
        if (d.getDepartementId() != null && DEPARTEMENTS_MASQUES_IDS.contains(d.getDepartementId())) {
            return true;
        }
        if (d.getNom() == null) return false;
        String norm = Normalizer.normalize(d.getNom(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .trim()
                .toUpperCase(Locale.ROOT);
        return DEPARTEMENTS_MASQUES_NOMS.contains(norm);
    }

    // =========================================
    // 2. AJOUTER UN DEPARTEMENT
    // =========================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Departement createDepartement(
            @RequestBody Departement departement) {

        String nom = normalizeNom(departement.getNom());

        verifierNom(nom, null);

        departement.setDepartementId(null);
        departement.setNom(nom);

        if (departement.getActif() == null) {
            departement.setActif(1);
        }

        verifierActif(departement.getActif());

        return repository.save(departement);
    }

    // =========================================
    // 3. MODIFIER UN DEPARTEMENT
    // =========================================

    @PutMapping("/{id}")
    public Departement updateDepartement(
            @PathVariable Long id,
            @RequestBody Departement details) {

        Departement departement = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Departement introuvable"
                ));

        String nom = normalizeNom(details.getNom());

        verifierNom(nom, id);

        departement.setNom(nom);
        departement.setDescription(details.getDescription());

        if (details.getActif() != null) {
            verifierActif(details.getActif());
            departement.setActif(details.getActif());
        }

        return repository.save(departement);
    }

    // =========================================
    // 4. ACTIVER / DESACTIVER UN DEPARTEMENT
    // =========================================

    @PatchMapping("/{id}/activation")
    public Departement updateActivation(
            @PathVariable Long id,
            @RequestBody ActivationRequest request) {

        Departement departement = repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Departement introuvable"
                ));

        if (request.actif() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le champ actif est obligatoire"
            );
        }

        verifierActif(request.actif());

        departement.setActif(request.actif());

        return repository.save(departement);
    }

    // =========================================
    // 5. VERIFICATION DU NOM UNIQUE
    // =========================================

    private void verifierNom(String nom, Long idExclu) {

        if (nom == null || nom.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le nom du departement est obligatoire"
            );
        }

        boolean existe = repository.findAll().stream()
                .filter(d -> !Objects.equals(
                        d.getDepartementId(), idExclu))
                .anyMatch(d -> normalizeNom(d.getNom())
                        .equalsIgnoreCase(nom));

        if (existe) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Un departement avec ce nom existe deja"
            );
        }
    }

    // =========================================
    // 6. NORMALISATION DU NOM
    // =========================================

    private String normalizeNom(String nom) {
        return nom == null ? null : nom.trim();
    }

    // =========================================
    // 7. VERIFICATION DU STATUT
    // =========================================

    private void verifierActif(Integer actif) {
        if (actif != 0 && actif != 1) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Le statut actif doit etre 0 ou 1"
            );
        }
    }

    // =========================================
    // 8. DTO ACTIVATION
    // =========================================

    public record ActivationRequest(Integer actif) {
    }
}
