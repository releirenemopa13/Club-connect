package clubconnect.model;

import java.time.LocalDateTime;
import java.time.LocalTime;

public class Event {
    private int id;
    private int clubId;
    private String title;
    private String description;
    private LocalDateTime eventDate;
    private String venue;
    private int capacity;
    private boolean budgetRequested;
    private String budgetStatus;
    private String clubName;
    private boolean cancelled = false;
    private int roomId;

    // --- NEW: Financial tracking fields ---
    private double approvedBudget;
    private double actualSpent;
    private String notes;

    // --- NEW: Time fields ---
    private LocalTime startTime;
    private LocalTime endTime;

    // --- Constructors ---
    public Event() {} // Needed for DAO and UI

    public Event(int id, int clubId, String title, String description,
                 LocalDateTime eventDate, String venue, int capacity,
                 boolean budgetRequested, String budgetStatus) {
        this.id = id;
        this.clubId = clubId;
        this.title = title;
        this.description = description;
        this.eventDate = eventDate;
        this.venue = venue;
        this.capacity = capacity;
        this.budgetRequested = budgetRequested;
        this.budgetStatus = budgetStatus;
    }

    // --- Getters & Setters ---
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getClubId() { return clubId; }
    public void setClubId(int clubId) { this.clubId = clubId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public LocalDateTime getEventDate() { return eventDate; }
    public void setEventDate(LocalDateTime eventDate) { this.eventDate = eventDate; }

    public String getVenue() { return venue; }
    public void setVenue(String venue) { this.venue = venue; }

    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }

    public boolean isBudgetRequested() { return budgetRequested; }
    public void setBudgetRequested(boolean budgetRequested) { this.budgetRequested = budgetRequested; }

    public String getBudgetStatus() { return budgetStatus; }
    public void setBudgetStatus(String budgetStatus) { this.budgetStatus = budgetStatus; }

    public String getClubName() { return clubName; }
    public void setClubName(String clubName) { this.clubName = clubName; }

    public boolean isCancelled() { return cancelled; }
    public void setCancelled(boolean cancelled) { this.cancelled = cancelled; }

    public int getRoomId() { return roomId; }
    public void setRoomId(int roomId) { this.roomId = roomId; }

    // --- Start/End Time ---
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }

    // --- NEW Financial Fields ---
    public double getApprovedBudget() { return approvedBudget; }
    public void setApprovedBudget(double approvedBudget) { this.approvedBudget = approvedBudget; }

    public double getActualSpent() { return actualSpent; }
    public void setActualSpent(double actualSpent) { this.actualSpent = actualSpent; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
