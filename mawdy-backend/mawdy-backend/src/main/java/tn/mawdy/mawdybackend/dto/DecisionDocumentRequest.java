package tn.mawdy.mawdybackend.dto;

public class DecisionDocumentRequest {

    private String action;
    private String justification;
    private Long destinationDepartementId;

    public DecisionDocumentRequest() {
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getJustification() {
        return justification;
    }

    public void setJustification(String justification) {
        this.justification = justification;
    }

    public Long getDestinationDepartementId() {
        return destinationDepartementId;
    }

    public void setDestinationDepartementId(Long destinationDepartementId) {
        this.destinationDepartementId = destinationDepartementId;
    }
}