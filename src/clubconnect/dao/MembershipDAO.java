package clubconnect.dao;

import clubconnect.model.User;
import clubconnect.model.ClubMembershipStatus;
import clubconnect.model.Club;
import clubconnect.db.DBManager;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MembershipDAO {

    /** ✅ Get all ACTIVE members of a club */
    public static List<User> getClubMembers(int clubId) {
        List<User> list = new ArrayList<>();
        String sql = """
            SELECT u.id, u.fullname, u.email
            FROM memberships m
            JOIN users u ON m.user_id = u.id
            WHERE m.club_id = ? AND m.status = 'ACTIVE'
        """;
        try (Connection con = DBManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, clubId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                User u = new User();
                u.setId(rs.getInt("id"));
                u.setFullname(rs.getString("fullname"));
                u.setEmail(rs.getString("email"));
                list.add(u);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    /** ✅ Get all clubs that a user has joined (status = ACTIVE) */
    public static List<Club> getClubsForMember(int userId) {
        List<Club> clubs = new ArrayList<>();
        String sql = """
            SELECT c.id, c.name, c.mission, c.category
            FROM memberships m
            JOIN clubs c ON m.club_id = c.id
            WHERE m.user_id = ? AND m.status = 'ACTIVE'
        """;

        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Club club = new Club();
                club.setId(rs.getInt("id"));
                club.setName(rs.getString("name"));
                club.setMission(rs.getString("mission"));
                club.setCategory(rs.getString("category"));
                clubs.add(club);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return clubs;
    }

    /** ✅ ALIAS for getClubsForMember — for UI compatibility */
    public static List<Club> getJoinedClubs(int memberId) {
        return getClubsForMember(memberId);
    }

    /** ✅ Get all PENDING membership requests for a club */
    public static List<User> getPendingMembers(int clubId) {
        List<User> list = new ArrayList<>();
        String sql = """
            SELECT u.id, u.fullname, u.email
            FROM memberships m
            JOIN users u ON m.user_id = u.id
            WHERE m.club_id = ? AND m.status = 'PENDING'
        """;
        try (Connection con = DBManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, clubId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                User u = new User();
                u.setId(rs.getInt("id"));
                u.setFullname(rs.getString("fullname"));
                u.setEmail(rs.getString("email"));
                list.add(u);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    /** ✅ Update a member’s status (PENDING → ACTIVE, etc.) */
    public static boolean updateStatus(int clubId, int userId, String newStatus) {
        String sql = "UPDATE memberships SET status=? WHERE club_id=? AND user_id=?";
        try (Connection con = DBManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, newStatus.toUpperCase());
            ps.setInt(2, clubId);
            ps.setInt(3, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** ✅ Remove a user from a club completely */
    public static boolean removeMember(int clubId, int userId) {
        String sql = "DELETE FROM memberships WHERE club_id=? AND user_id=?";
        try (Connection con = DBManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, clubId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** ✅ Count active members in a club */
    public static int countActiveMembers(int clubId) {
        String sql = "SELECT COUNT(*) FROM memberships WHERE club_id=? AND status='ACTIVE'";
        try (Connection con = DBManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, clubId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    /** ✅ Check if a user is already a member or has a pending application */
    public static boolean isMemberOrPending(int clubId, int userId) {
        String sql = """
            SELECT COUNT(*) 
            FROM memberships 
            WHERE club_id=? AND user_id=? AND status IN ('ACTIVE','PENDING')
        """;
        try (Connection con = DBManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, clubId);
            ps.setInt(2, userId);
            ResultSet rs = ps.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** ✅ Submit a club membership application */
    public static boolean applyToClub(int clubId, int userId, String message) {
        String sql = "INSERT INTO memberships (club_id, user_id, status, applied_at) VALUES (?, ?, 'PENDING', NOW())";
        try (Connection con = DBManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, clubId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLIntegrityConstraintViolationException e) {
            System.err.println("⚠️ Duplicate membership or invalid foreign key: " + e.getMessage());
            return false;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** ✅ Retrieve all ACTIVE club IDs for a user */
    public static List<Integer> getJoinedClubIds(int userId) {
        List<Integer> ids = new ArrayList<>();
        String sql = "SELECT club_id FROM memberships WHERE user_id=? AND status='ACTIVE'";
        try (Connection con = DBManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) ids.add(rs.getInt("club_id"));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return ids;
    }

    /** ✅ Fetch all club membership statuses for a user */
    public static List<ClubMembershipStatus> getClubMembershipStatus(int userId) {
        List<ClubMembershipStatus> list = new ArrayList<>();
        String sql = """
            SELECT c.name AS club_name, m.status
            FROM memberships m
            JOIN clubs c ON m.club_id = c.id
            WHERE m.user_id = ?
        """;
        try (Connection con = DBManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new ClubMembershipStatus(
                        rs.getString("club_name"),
                        rs.getString("status")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    /** ✅ Get a user's membership status for a specific club */
    public static String getMembershipStatus(int clubId, int userId) {
        String sql = "SELECT status FROM memberships WHERE club_id=? AND user_id=?";
        try (Connection con = DBManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, clubId);
            ps.setInt(2, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getString("status");
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return "UNKNOWN";
    }

    public static Club getClubByUserId(int userId) {
    String sql = """
        SELECT c.* FROM memberships m
        JOIN clubs c ON m.club_id = c.id
        WHERE m.user_id = ?
    """;
    try (Connection conn = clubconnect.db.DBManager.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setInt(1, userId);
        ResultSet rs = ps.executeQuery();
        if (rs.next()) {
            Club c = new Club();
            c.setId(rs.getInt("id"));
            c.setName(rs.getString("name"));
            c.setCategory(rs.getString("category"));
            c.setStatus(rs.getString("status"));
            return c;
        }
    } catch (SQLException ex) {
        ex.printStackTrace();
    }
    return null;
}

}
