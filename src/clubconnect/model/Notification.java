package clubconnect.model;

import java.sql.Timestamp;

/**
 * Notification model represents announcements sent globally or to a specific club.
 */
public class Notification {
    private int id;
    private Integer clubId;  // can be null for global notifications
    private String message;
    private Timestamp createdAt;

    public Notification() {}

    public Notification(int id, Integer clubId, String message, Timestamp createdAt) {
        this.id = id;
        this.clubId = clubId;
        this.message = message;
        this.createdAt = createdAt;
    }

    // --- Getters & Setters ---
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Integer getClubId() {
        return clubId;
    }

    public void setClubId(Integer clubId) {
        this.clubId = clubId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    // --- Helper methods ---
    @Override
    public String toString() {
        String target = (clubId == null) ? "Global" : ("Club ID: " + clubId);
        return "[" + target + "] " + message + " (" + createdAt + ")";
    }
}
