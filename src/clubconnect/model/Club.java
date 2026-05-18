package clubconnect.model;

public class Club {
    private int id;
    private String name;
    private String category;
    private String mission;
    private String status;
    private int leaderUserId;
    private int leaderId;


    // Extra display / computed fields
    private String leaderName;   // for UI use
    private int memberCount;     // for UI use

    // --- Constructors ---
    public Club() {}

    // Full constructor
    public Club(int id, String name, String category, String mission, String status, int leaderUserId) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.mission = mission;
        this.status = status;
        this.leaderUserId = leaderUserId;
    }

    // Minimal constructor (for list displays)
    public Club(int id, String name, String category, String status) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.status = status;
    }

    // --- Getters and Setters ---
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getMission() {
        return mission;
    }

    public void setMission(String mission) {
        this.mission = mission;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getLeaderUserId() {
        return leaderUserId;
    }

    public void setLeaderUserId(int leaderUserId) {
        this.leaderUserId = leaderUserId;
    }

    public int getLeaderId() {
        return leaderUserId;
    }

    // --- Additional UI helpers ---
    public String getLeaderName() {
        return leaderName;
    }

    public void setLeaderName(String leaderName) {
        this.leaderName = leaderName;
    }

    public int getMemberCount() {
        return memberCount;
    }

    public void setMemberCount(int memberCount) {
        this.memberCount = memberCount;
    }

    @Override
    public String toString() {
        return name + " (" + category + ")";
    }



public void setLeaderId(int leaderId) {
    this.leaderId = leaderId;
}

}
