package tn.mawdy.mawdybackend.dto;

import java.math.BigDecimal;
import java.util.Map;

/** Lecture seule des compteurs Finance et des montants ventilés par devise. */
public class FinanceStatsResponse {

    private final String fonctionFinance;
    private final long countPending;
    private final long countValidated;
    private final long countArchived;
    private final long countRejected;
    private final Map<String, BigDecimal> amountsPendingByCurrency;
    private final Map<String, BigDecimal> amountsValidatedByCurrency;
    private final Map<String, BigDecimal> amountsArchivedByCurrency;

    public FinanceStatsResponse(
            String fonctionFinance,
            long countPending,
            long countValidated,
            long countArchived,
            long countRejected,
            Map<String, BigDecimal> amountsPendingByCurrency,
            Map<String, BigDecimal> amountsValidatedByCurrency,
            Map<String, BigDecimal> amountsArchivedByCurrency) {
        this.fonctionFinance = fonctionFinance;
        this.countPending = countPending;
        this.countValidated = countValidated;
        this.countArchived = countArchived;
        this.countRejected = countRejected;
        this.amountsPendingByCurrency = Map.copyOf(amountsPendingByCurrency);
        this.amountsValidatedByCurrency = Map.copyOf(amountsValidatedByCurrency);
        this.amountsArchivedByCurrency = Map.copyOf(amountsArchivedByCurrency);
    }

    public String getFonctionFinance() { return fonctionFinance; }
    public long getCountPending() { return countPending; }
    public long getCountValidated() { return countValidated; }
    public long getCountArchived() { return countArchived; }
    public long getCountRejected() { return countRejected; }
    public Map<String, BigDecimal> getAmountsPendingByCurrency() { return amountsPendingByCurrency; }
    public Map<String, BigDecimal> getAmountsValidatedByCurrency() { return amountsValidatedByCurrency; }
    public Map<String, BigDecimal> getAmountsArchivedByCurrency() { return amountsArchivedByCurrency; }
}
