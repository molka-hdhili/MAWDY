package tn.mawdy.mawdybackend.controller;

import java.security.Principal;
import java.util.Locale;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import tn.mawdy.mawdybackend.dto.FinanceStatsResponse;
import tn.mawdy.mawdybackend.entity.Utilisateur;
import tn.mawdy.mawdybackend.repository.UtilisateurRepository;
import tn.mawdy.mawdybackend.service.FinanceStatsService;

/**
 * Contrôleur REST exposant l'endpoint unique des statistiques du département Finance.
 */
@RestController
@RequestMapping("/api/finance")
public class FinanceStatsController {

    private static final Long ROLE_FINANCE = 4L;
    private static final Long DEPT_FINANCE = 6L;

    private final UtilisateurRepository utilisateurRepository;
    private final FinanceStatsService financeStatsService;

    public FinanceStatsController(
            UtilisateurRepository utilisateurRepository,
            FinanceStatsService financeStatsService) {
        this.utilisateurRepository = utilisateurRepository;
        this.financeStatsService = financeStatsService;
    }

    /**
     * Retourne les statistiques Finance correspondant à l'utilisateur authentifié (CONTROLLER ou SM).
     */
    @GetMapping("/stats")
    public ResponseEntity<FinanceStatsResponse> getFinanceStats(Principal principal) {
        Utilisateur utilisateur = getUtilisateurConnecte(principal);

        if (!ROLE_FINANCE.equals(utilisateur.getRoleId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "votre role n'est pas autorisé ");
        }

        if (!DEPT_FINANCE.equals(utilisateur.getDepartementId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "L'utilisateur n'appartient pas au département Finance.");
        }

        String fonctionFinance = utilisateur.getFonctionFinance() == null
                ? null
                : utilisateur.getFonctionFinance().trim().toUpperCase(Locale.ROOT);

        if (!"CONTROLLER".equals(fonctionFinance)
                && !"PAYMENT_OFFICER".equals(fonctionFinance)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "verifier votre role");
        }

        return ResponseEntity.ok(financeStatsService.computeStats(utilisateur));
    }

    private Utilisateur getUtilisateurConnecte(Principal principal) {
        if (principal == null || principal.getName() == null || principal.getName().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Utilisateur non authentifié.");
        }

        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(principal.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Utilisateur introuvable."));

        if (utilisateur.getActif() == null || utilisateur.getActif() != 1) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Compte utilisateur inactif.");
        }

        return utilisateur;
    }
}
