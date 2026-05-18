package clubconnect.dao;

import clubconnect.db.DBManager;
import clubconnect.model.Club;

import javax.swing.*;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ClubDAO {

    // ------------------------------------------------------------------
    // GET CLUB BY LEADER
    // ------------------------------------------------------------------
    public static Club getClubByLeader(int leaderId) {
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM clubs WHERE leader_user_id=?")) {
            ps.setInt(1, leaderId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                Club c = new Club();
                c.setId(rs.getInt("id"));
                c.setName(rs.getString("name"));
                c.setCategory(rs.getString("category"));
                c.setMission(rs.getString("mission"));
                c.setStatus(rs.getString("status"));
                c.setLeaderUserId(rs.getInt("leader_user_id"));
                return c;
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return null;
    }

    // ------------------------------------------------------------------
    // UPDATE CLUB DETAILS
    // ------------------------------------------------------------------
    public static boolean updateClub(Club c) {
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE clubs SET name=?, category=?, mission=? WHERE id=?")) {
            ps.setString(1, c.getName());
            ps.setString(2, c.getCategory());
            ps.setString(3, c.getMission());
            ps.setInt(4, c.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    // ------------------------------------------------------------------
    // CHECK IF LEADER ALREADY ASSIGNED
    // ------------------------------------------------------------------
    public static boolean isLeaderAssigned(int leaderId) {
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM clubs WHERE leader_user_id=?")) {
            ps.setInt(1, leaderId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1) > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return false;
    }

    // ------------------------------------------------------------------
    // GET ALL CLUBS (optional filter)
    // ------------------------------------------------------------------
    public static List<Club> getClubs(String status) {
        List<Club> list = new ArrayList<>();
        String sql = (status == null)
                ? "SELECT c.*, u.fullname AS leader_name FROM clubs c LEFT JOIN users u ON c.leader_user_id = u.id"
                : "SELECT c.*, u.fullname AS leader_name FROM clubs c LEFT JOIN users u ON c.leader_user_id = u.id WHERE c.status=?";

        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (status != null) ps.setString(1, status);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Club c = new Club();
                c.setId(rs.getInt("id"));
                c.setName(rs.getString("name"));
                c.setCategory(rs.getString("category"));
                c.setMission(rs.getString("mission"));
                c.setStatus(rs.getString("status"));
                c.setLeaderUserId(rs.getInt("leader_user_id"));
                c.setLeaderName(rs.getString("leader_name"));
                list.add(c);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    // ------------------------------------------------------------------
    // UPDATE CLUB STATUS
    // ------------------------------------------------------------------
    public static boolean updateStatus(int clubId, String newStatus) {
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("UPDATE clubs SET status=? WHERE id=?")) {
            ps.setString(1, newStatus);
            ps.setInt(2, clubId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    // ------------------------------------------------------------------
    // CREATE A NEW CLUB (DEFAULT ACTIVE)
    // ------------------------------------------------------------------
    public static boolean createClub(String name, String category, String mission, Integer leaderUserId) {
        String sql = "INSERT INTO clubs (name, category, mission, status, leader_user_id) VALUES (?, ?, ?, 'ACTIVE', ?)";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, name);
            ps.setString(2, category);
            ps.setString(3, mission);

            if (leaderUserId == null) ps.setNull(4, Types.INTEGER);
            else ps.setInt(4, leaderUserId);

            ps.executeUpdate();

            JOptionPane.showMessageDialog(null,
                    "Club \"" + name + "\" created successfully and set to ACTIVE!",
                    "Club Created",
                    JOptionPane.INFORMATION_MESSAGE);
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null,
                    "Failed to create club: " + e.getMessage(),
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    // ------------------------------------------------------------------
    // ASSIGN LEADER
    // ------------------------------------------------------------------
    public static boolean assignLeaderToClub(int clubId, int leaderId) {
        return performLeaderAssignment(clubId, leaderId);
    }

    private static boolean performLeaderAssignment(int clubId, int leaderId) {
        String getOldLeader = "SELECT leader_user_id FROM clubs WHERE id=?";
        String demoteOld = "UPDATE users SET role='MEMBER' WHERE id=?";
        String promoteNew = "UPDATE users SET role='LEADER' WHERE id=?";
        String updateClub = "UPDATE clubs SET leader_user_id=? WHERE id=?";
        String checkConflict = "SELECT COUNT(*) FROM clubs WHERE leader_user_id=? AND id<>?";

        try (Connection conn = DBManager.getConnection()) {
            conn.setAutoCommit(false);

            // Check conflict
            try (PreparedStatement ps = conn.prepareStatement(checkConflict)) {
                ps.setInt(1, leaderId);
                ps.setInt(2, clubId);
                ResultSet rs = ps.executeQuery();
                if (rs.next() && rs.getInt(1) > 0) {
                    JOptionPane.showMessageDialog(null,
                            "This user already leads another club!",
                            "Leader Conflict",
                            JOptionPane.WARNING_MESSAGE);
                    conn.rollback();
                    return false;
                }
            }

            // Get old leader
            Integer oldLeaderId = null;
            try (PreparedStatement ps = conn.prepareStatement(getOldLeader)) {
                ps.setInt(1, clubId);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    int val = rs.getInt("leader_user_id");
                    if (!rs.wasNull()) oldLeaderId = val;
                }
            }

            // Promote new
            try (PreparedStatement ps = conn.prepareStatement(promoteNew)) {
                ps.setInt(1, leaderId);
                ps.executeUpdate();
            }

            // Demote old
            if (oldLeaderId != null && oldLeaderId != leaderId) {
                try (PreparedStatement ps = conn.prepareStatement(demoteOld)) {
                    ps.setInt(1, oldLeaderId);
                    ps.executeUpdate();
                }
            }

            // Update club record
            try (PreparedStatement ps = conn.prepareStatement(updateClub)) {
                ps.setInt(1, leaderId);
                ps.setInt(2, clubId);
                ps.executeUpdate();
            }

            conn.commit();
            JOptionPane.showMessageDialog(null, "Leader assigned successfully!");
            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null,
                    "Failed to assign leader: " + e.getMessage(),
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }

    // ------------------------------------------------------------------
    // GET DISTINCT CATEGORIES
    // ------------------------------------------------------------------
    public static List<String> getCategories() {
        List<String> list = new ArrayList<>();
        String sql = "SELECT DISTINCT category FROM clubs WHERE category IS NOT NULL ORDER BY category";
        try (Connection conn = DBManager.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(rs.getString("category"));
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    // ------------------------------------------------------------------
    // SEARCH CLUBS BY NAME AND CATEGORY
    // ------------------------------------------------------------------
    public static List<Club> searchClubs(String keyword, String category) {
        List<Club> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder();
        sql.append("SELECT c.*, u.fullname AS leader_name, ");
        sql.append("(SELECT COUNT(*) FROM memberships m WHERE m.club_id=c.id AND m.status='ACTIVE') AS member_count ");
        sql.append("FROM clubs c LEFT JOIN users u ON c.leader_user_id=u.id WHERE 1=1 ");

        if (keyword != null && !keyword.isBlank()) sql.append("AND (c.name LIKE ? OR c.mission LIKE ?) ");
        if (category != null && !category.isBlank()) sql.append("AND c.category=? ");
        sql.append("ORDER BY c.id DESC");

        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            int i = 1;
            if (keyword != null && !keyword.isBlank()) {
                String like = "%" + keyword + "%";
                ps.setString(i++, like);
                ps.setString(i++, like);
            }
            if (category != null && !category.isBlank()) {
                ps.setString(i++, category);
            }

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Club c = new Club();
                c.setId(rs.getInt("id"));
                c.setName(rs.getString("name"));
                c.setCategory(rs.getString("category"));
                c.setMission(rs.getString("mission"));
                c.setStatus(rs.getString("status"));
                c.setLeaderUserId(rs.getInt("leader_user_id"));
                c.setLeaderName(rs.getString("leader_name"));
                c.setMemberCount(rs.getInt("member_count"));
                list.add(c);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    public static Club getClubByLeaderId(int leaderId) {
    String sql = "SELECT * FROM clubs WHERE leader_user_id=?";
    try (Connection conn = clubconnect.db.DBManager.getConnection();
         PreparedStatement ps = conn.prepareStatement(sql)) {
        ps.setInt(1, leaderId);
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


    public static Club getClubByMember(int memberId) {
    String sql = "SELECT c.* FROM clubs c " +
                 "JOIN memberships m ON c.id = m.club_id " +
                 "WHERE m.user_id = ?";
    try (Connection conn = DBManager.getConnection();
         PreparedStatement stmt = conn.prepareStatement(sql)) {
        stmt.setInt(1, memberId);
        ResultSet rs = stmt.executeQuery();
        if (rs.next()) {
            Club c = new Club();
            c.setId(rs.getInt("id"));
            c.setName(rs.getString("name"));
            c.setCategory(rs.getString("category"));
            c.setMission(rs.getString("mission"));
            c.setLeaderUserId(rs.getInt("leader_id"));


            return c;
        }
    } catch (SQLException e) {
        e.printStackTrace();
    }
    return null;
}


}
