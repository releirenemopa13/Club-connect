package clubconnect.dao;

import clubconnect.db.DBManager;
import clubconnect.model.Notification;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class NotificationDAO {

    public static boolean sendNotification(Integer clubId, String message) {
        String sql = "INSERT INTO notifications (club_id, message) VALUES (?, ?)";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (clubId != null) ps.setInt(1, clubId);
            else ps.setNull(1, Types.INTEGER);
            ps.setString(2, message);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    public static boolean sendGlobalNotification(String message) {
        return sendNotification(null, message);
    }

    /** ✅ Return List<Notification> instead of List<String> */
    public static List<Notification> getAllNotifications() {
        List<Notification> list = new ArrayList<>();
        try (Connection conn = DBManager.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM notifications ORDER BY created_at DESC")) {
            while (rs.next()) {
                Notification n = new Notification(
                        rs.getInt("id"),
                        rs.getObject("club_id") == null ? null : rs.getInt("club_id"),
                        rs.getString("message"),
                        rs.getTimestamp("created_at")
                );
                list.add(n);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    /** ✅ Also returns List<Notification> */
    public static List<Notification> getNotificationsByClub(int clubId) {
        List<Notification> list = new ArrayList<>();
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "SELECT * FROM notifications WHERE club_id=? ORDER BY created_at DESC")) {
            ps.setInt(1, clubId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Notification n = new Notification(
                        rs.getInt("id"),
                        rs.getObject("club_id") == null ? null : rs.getInt("club_id"),
                        rs.getString("message"),
                        rs.getTimestamp("created_at")
                );
                list.add(n);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    public static void cancelNotificationsByEvent(int eventId) {
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "DELETE FROM notifications WHERE message LIKE ?")) {
            ps.setString(1, "%Event ID: " + eventId + "%");
            ps.executeUpdate();
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
    }
}
