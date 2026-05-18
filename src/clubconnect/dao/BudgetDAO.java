package clubconnect.dao;

import clubconnect.db.DBManager;
import clubconnect.model.Budget;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BudgetDAO {

    /** ============================
     *  LEADER — Request a Budget
     *  ============================ */
    public static boolean requestBudget(int clubId, int eventId, double amount, String reason) {
        String sql = """
            INSERT INTO budgets (club_id, event_id, amount_requested, reason, status)
            VALUES (?, ?, ?, ?, 'PENDING')
        """;
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, clubId);
            ps.setInt(2, eventId);
            ps.setDouble(3, amount);
            ps.setString(4, reason);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            System.err.println("❌ Failed to request budget: " + ex.getMessage());
            return false;
        }
    }

    /** ============================
     *  ADMIN — Approve or Reject
     *  ============================ */
    public static boolean updateBudgetStatus(int budgetId, String newStatus, String rejectionReason, int adminId) {
        String sql = """
            UPDATE budgets 
            SET status=?, rejection_reason=?, reviewed_by=?, updated_at=NOW() 
            WHERE id=?
        """;
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, newStatus);
            ps.setString(2, rejectionReason);
            ps.setInt(3, adminId);
            ps.setInt(4, budgetId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            System.err.println("❌ Failed to update budget status: " + ex.getMessage());
            return false;
        }
    }

    /** ============================
     *  LEADER — View Budgets
     *  ============================ */
    public static List<String> getBudgetsByClub(int clubId) {
        List<String> list = new ArrayList<>();
        String sql = """
            SELECT b.id, e.title, b.amount_requested, b.status, b.reason, b.rejection_reason 
            FROM budgets b 
            JOIN events e ON b.event_id = e.id 
            WHERE b.club_id=? 
            ORDER BY b.created_at DESC
        """;
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, clubId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                String status = rs.getString("status");
                String reason = rs.getString("reason");
                String eventTitle = rs.getString("title");
                String rej = rs.getString("rejection_reason");
                double amt = rs.getDouble("amount_requested");

                StringBuilder msg = new StringBuilder();
                msg.append(eventTitle)
                   .append(" | R").append(String.format("%.2f", amt))
                   .append(" | ").append(status);

                if (reason != null && !reason.isEmpty())
                    msg.append(" | ").append(reason);

                if (rej != null && !rej.isEmpty())
                    msg.append(" | ❌ Rejected Reason: ").append(rej);

                list.add(msg.toString());
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    /** ============================
     *  ADMIN — View All Budgets
     *  ============================ */
    public static List<Budget> getAllBudgets() {
        List<Budget> list = new ArrayList<>();
        String sql = """
            SELECT b.*, c.name AS club_name, e.title AS event_title
            FROM budgets b
            JOIN clubs c ON b.club_id = c.id
            JOIN events e ON b.event_id = e.id
            ORDER BY b.created_at DESC
        """;
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Budget b = new Budget();
                b.setId(rs.getInt("id"));
                b.setClubId(rs.getInt("club_id"));
                b.setEventId(rs.getInt("event_id"));
                b.setClubName(rs.getString("club_name"));
                b.setEventTitle(rs.getString("event_title"));
                b.setAmountRequested(rs.getDouble("amount_requested"));
                b.setReason(rs.getString("reason"));
                b.setStatus(rs.getString("status"));
                b.setRejectionReason(rs.getString("rejection_reason"));
                b.setReviewedBy(rs.getInt("reviewed_by"));
                b.setCreatedAt(rs.getTimestamp("created_at"));
                list.add(b);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    /** ============================
     *  EVENT CASCADE — Cancel budgets when event is removed
     *  ============================ */
    public static boolean cancelBudgetsByEvent(int eventId) {
        String sql = "UPDATE budgets SET status='CANCELLED' WHERE event_id=?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, eventId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }
}
