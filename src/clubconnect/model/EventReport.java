package clubconnect.model;

public class EventReport {
    private int eventId;
    private String eventName;
    private double approvedBudget;
    private double actualSpent;
    private double difference;
    private double percentUsed;
    private String notes;

    public int getEventId() { return eventId; }
    public void setEventId(int eventId) { this.eventId = eventId; }

    public String getEventName() { return eventName; }
    public void setEventName(String eventName) { this.eventName = eventName; }

    public double getApprovedBudget() { return approvedBudget; }
    public void setApprovedBudget(double approvedBudget) { this.approvedBudget = approvedBudget; }

    public double getActualSpent() { return actualSpent; }
    public void setActualSpent(double actualSpent) { this.actualSpent = actualSpent; }

    public double getDifference() { return difference; }
    public void setDifference(double difference) { this.difference = difference; }

    public double getPercentUsed() { return percentUsed; }
    public void setPercentUsed(double percentUsed) { this.percentUsed = percentUsed; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
