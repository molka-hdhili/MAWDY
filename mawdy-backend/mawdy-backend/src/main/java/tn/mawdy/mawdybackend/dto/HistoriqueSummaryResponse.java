package tn.mawdy.mawdybackend.dto;

/**
 * Résumé léger des activités récentes pour le Dashboard principal.
 */
public class HistoriqueSummaryResponse {

    private long totalActivities;
    private long recentActivities24h;
    private long recentActivities7d;

    public HistoriqueSummaryResponse() {
    }

    public HistoriqueSummaryResponse(long totalActivities, long recentActivities24h, long recentActivities7d) {
        this.totalActivities = totalActivities;
        this.recentActivities24h = recentActivities24h;
        this.recentActivities7d = recentActivities7d;
    }

    public long getTotalActivities() {
        return totalActivities;
    }

    public void setTotalActivities(long totalActivities) {
        this.totalActivities = totalActivities;
    }

    public long getRecentActivities24h() {
        return recentActivities24h;
    }

    public void setRecentActivities24h(long recentActivities24h) {
        this.recentActivities24h = recentActivities24h;
    }

    public long getRecentActivities7d() {
        return recentActivities7d;
    }

    public void setRecentActivities7d(long recentActivities7d) {
        this.recentActivities7d = recentActivities7d;
    }
}
