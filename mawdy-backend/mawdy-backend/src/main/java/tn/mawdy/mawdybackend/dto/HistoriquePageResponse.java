package tn.mawdy.mawdybackend.dto;

import java.util.List;

/**
 * Réponse paginée et facettée pour le journal d'audit global.
 */
public class HistoriquePageResponse {

    private List<HistoriqueGlobalResponse> items;
    private long total;
    private int page;
    private int size;
    private int totalPages;
    private List<FilterOption> availableUsers;
    private List<FilterOption> availableServices;
    private List<ActionOption> availableActions;

    public HistoriquePageResponse() {
    }

    public List<HistoriqueGlobalResponse> getItems() {
        return items;
    }

    public void setItems(List<HistoriqueGlobalResponse> items) {
        this.items = items;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }

    public List<FilterOption> getAvailableUsers() {
        return availableUsers;
    }

    public void setAvailableUsers(List<FilterOption> availableUsers) {
        this.availableUsers = availableUsers;
    }

    public List<FilterOption> getAvailableServices() {
        return availableServices;
    }

    public void setAvailableServices(List<FilterOption> availableServices) {
        this.availableServices = availableServices;
    }

    public List<ActionOption> getAvailableActions() {
        return availableActions;
    }

    public void setAvailableActions(List<ActionOption> availableActions) {
        this.availableActions = availableActions;
    }

    public static class FilterOption {
        private Long id;
        private String label;

        public FilterOption() {
        }

        public FilterOption(Long id, String label) {
            this.id = id;
            this.label = label;
        }

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }
    }

    public static class ActionOption {
        private String code;
        private String label;

        public ActionOption() {
        }

        public ActionOption(String code, String label) {
            this.code = code;
            this.label = label;
        }

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }
    }
}
