package clubconnect.dao;

import clubconnect.db.DBManager;
import clubconnect.model.Discussion;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DiscussionDAO {

    public static boolean addMessage(int clubId, int userId, String message) {
        String sql = "INSERT INTO discussions (club_id, user_id, message) VALUES (?, ?, ?)";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clubId);
            ps.setInt(2, userId);
            ps.setString(3, message);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            System.err.println("❌ Failed to add message: " + ex.getMessage());
            return false;
        }
    }

    public static List<Discussion> getDiscussionsByClub(int clubId) {
        List<Discussion> list = new ArrayList<>();
        String sql = """
            SELECT d.*, u.fullname AS user_name
            FROM discussions d
            JOIN users u ON d.user_id = u.id
            WHERE d.club_id = ?
            ORDER BY d.created_at DESC
        """;
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clubId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Discussion d = new Discussion();
                d.setId(rs.getInt("id"));
                d.setClubId(rs.getInt("club_id"));
                d.setUserId(rs.getInt("user_id"));
                d.setMessage(rs.getString("message"));
                d.setCreatedAt(rs.getTimestamp("created_at"));
                d.setUserName(rs.getString("user_name"));
                list.add(d);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            System.err.println("❌ Failed to load discussions: " + ex.getMessage());
        }
        return list;
    }
}
