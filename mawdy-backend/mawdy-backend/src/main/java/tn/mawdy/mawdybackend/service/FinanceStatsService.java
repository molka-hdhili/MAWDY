package tn.mawdy.mawdybackend.service;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import jakarta.persistence.EntityManager;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import tn.mawdy.mawdybackend.dto.FinanceStatsResponse;
import tn.mawdy.mawdybackend.entity.Utilisateur;

/**
 * Service de calcul en lecture seule des statistiques du département Finance
 * à partir des données réelles de la base Oracle via EntityManager.
 */
@Service
public class FinanceStatsService {

    private static final Long DEPT_FINANCE = 6L;

    private static final Long STATUT_VALIDE = 23L;
    private static final Long STATUT_RETOUR_CORRECTION = 25L;
    private static final Long STATUT_TRANSMIS_FINANCE = 26L;
    private static final Long STATUT_ARCHIVE = 28L;

    private static final String ACTION_REJETER = "REJETER";
    private static final String FONCTION_CONTROLLER = "CONTROLLER";
    private static final String FONCTION_PAYMENT_OFFICER = "PAYMENT_OFFICER";

    private final EntityManager entityManager;

    public FinanceStatsService(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    /**
     * Calcule les statistiques correspondant à la fonction Finance de l'utilisateur authentifié.
     */
    @Transactional(readOnly = true)
    public FinanceStatsResponse computeStats(Utilisateur utilisateur) {
        if (utilisateur == null || utilisateur.getFonctionFinance() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Fonction Finance absente ou non autorisée.");
        }

        String fonction = utilisateur.getFonctionFinance()
                .trim()
                .toUpperCase(Locale.ROOT);

        if (FONCTION_CONTROLLER.equals(fonction)) {
            return computeControllerStats();
        }
        if (FONCTION_PAYMENT_OFFICER.equals(fonction)) {
            return computePaymentOfficerStats();
        }

        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "Fonction Finance non reconnue : " + utilisateur.getFonctionFinance());
    }

    private FinanceStatsResponse computeControllerStats() {
        DocumentAggregation pending = aggregateDocuments(STATUT_TRANSMIS_FINANCE, false);
        DocumentAggregation validated = aggregateDocuments(STATUT_VALIDE, false);
        long rejectedCount = countRejets(FONCTION_CONTROLLER, STATUT_RETOUR_CORRECTION);

        return new FinanceStatsResponse(
                FONCTION_CONTROLLER,
                pending.count(),
                validated.count(),
                0L,
                rejectedCount,
                pending.amountsByCurrency(),
                validated.amountsByCurrency(),
                Map.of());
    }

    private FinanceStatsResponse computePaymentOfficerStats() {
        DocumentAggregation pending = aggregateDocuments(STATUT_VALIDE, false);
        DocumentAggregation archived = aggregateDocuments(STATUT_ARCHIVE, true);
        long rejectedCount = countRejets(FONCTION_PAYMENT_OFFICER, STATUT_TRANSMIS_FINANCE);

        return new FinanceStatsResponse(
                FONCTION_PAYMENT_OFFICER,
                pending.count(),
                0L,
                archived.count(),
                rejectedCount,
                pending.amountsByCurrency(),
                Map.of(),
                archived.amountsByCurrency());
    }

    private DocumentAggregation aggregateDocuments(Long statutId, boolean archivedOnly) {
        String archiveCondition = archivedOnly
                ? "AND d.archive = 1"
                : "AND (d.archive IS NULL OR d.archive <> 1)";

        String jpql = "SELECT d.devise, COUNT(d), SUM(d.montant) "
                + "FROM Document d "
                + "WHERE d.departementActuelId = :departementId "
                + "AND d.statutId = :statutId "
                + archiveCondition
                + " GROUP BY d.devise";

        var rows = entityManager.createQuery(jpql, Object[].class)
                .setParameter("departementId", DEPT_FINANCE)
                .setParameter("statutId", statutId)
                .getResultList();

        long count = 0L;
        Map<String, BigDecimal> amountsByCurrency = new LinkedHashMap<>();
        for (Object[] row : rows) {
            String currency = row[0] == null || row[0].toString().isBlank()
                    ? "NON RENSEIGNÉE"
                    : row[0].toString().trim().toUpperCase(Locale.ROOT);
            count += row[1] != null ? ((Number) row[1]).longValue() : 0L;
            BigDecimal amount = row[2] != null ? (BigDecimal) row[2] : BigDecimal.ZERO;
            amountsByCurrency.put(currency, amount);
        }
        return new DocumentAggregation(count, Map.copyOf(amountsByCurrency));
    }

    private long countRejets(String fonctionFinance, Long nouveauStatutId) {
        // Les rejets sont comptés par événement dans HISTORIQUE_DOCUMENT.
        // Limite connue du modèle : FONCTION_FINANCE est lue sur l'état actuel de UTILISATEUR
        // car HISTORIQUE_DOCUMENT ne stocke pas la fonction de l'auteur à la date du rejet.
        String jpql = "SELECT COUNT(h) "
                + "FROM HistoriqueDocument h "
                + "WHERE UPPER(h.action) = :action "
                + "AND h.nouveauStatutId = :nouveauStatutId "
                + "AND h.utilisateurId IN ("
                + "SELECT u.utilisateurId "
                + "FROM Utilisateur u "
                + "WHERE u.departementId = :departementId "
                + "AND UPPER(u.fonctionFinance) = :fonctionFinance"
                + ")";

        Long count = entityManager.createQuery(jpql, Long.class)
                .setParameter("action", ACTION_REJETER)
                .setParameter("nouveauStatutId", nouveauStatutId)
                .setParameter("departementId", DEPT_FINANCE)
                .setParameter("fonctionFinance", fonctionFinance)
                .getSingleResult();

        return count != null ? count : 0L;
    }

    private record DocumentAggregation(long count, Map<String, BigDecimal> amountsByCurrency) {
    }
}
