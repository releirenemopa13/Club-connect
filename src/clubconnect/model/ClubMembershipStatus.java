package clubconnect.model;

public class ClubMembershipStatus {
    private String clubName;
    private String status;

    public ClubMembershipStatus(String clubName, String status) {
        this.clubName = clubName;
        this.status = status;
    }

    public String getClubName() {
        return clubName;
    }

    public void setClubName(String clubName) {
        this.clubName = clubName;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
