package clubconnect.dao;

import clubconnect.db.DBManager;
import clubconnect.model.Event;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class EventDAO {

    /** Fetch all events belonging to a specific club, joined with budgets (safe for missing column) */
    public static List<Event> getEventsByClub(int clubId) {
        List<Event> list = new ArrayList<>();

        String sql = """
    SELECT e.*, 
           b.amount_requested AS budget_amount,
           b.status AS budget_status
    FROM events e
    LEFT JOIN budgets b ON e.id = b.event_id
    WHERE e.club_id = ?
    ORDER BY e.event_date DESC
""";

        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, clubId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Event e = new Event();
                e.setId(rs.getInt("id"));
                e.setClubId(rs.getInt("club_id"));
                e.setTitle(rs.getString("title"));
                e.setDescription(rs.getString("description"));

                Timestamp ts = rs.getTimestamp("event_date");
                if (ts != null) e.setEventDate(ts.toLocalDateTime());

                e.setVenue(rs.getString("venue"));
                e.setCapacity(rs.getInt("capacity"));
                e.setBudgetRequested(rs.getBoolean("budget_requested"));
                e.setBudgetStatus(rs.getString("budget_status"));

                list.add(e);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
            System.err.println("❌ Failed to load events: " + ex.getMessage());
        }
        return list;
    }

    /** Insert a new event (with room, times, and budget info) */
    public static boolean createEvent(Event e) {
        // ✅ Prevent double-booking of rooms (if room_id is given)
        if (e.getRoomId() > 0 && isRoomBooked(e.getRoomId(), e.getEventDate())) {
            System.err.println("❌ Room " + e.getRoomId() + " is already booked for that date/time.");
            return false;
        }

        String sql = """
            INSERT INTO events 
            (club_id, title, description, event_date, start_time, end_time, room_id, venue, capacity, 
             budget_requested, budget_status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;

        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, e.getClubId());
            ps.setString(2, e.getTitle());
            ps.setString(3, e.getDescription() == null ? "" : e.getDescription());
            ps.setTimestamp(4, Timestamp.valueOf(e.getEventDate()));

            // ✅ Times (fallback to null if not set)
            ps.setTime(5, e.getStartTime() != null ? Time.valueOf(e.getStartTime()) : null);
            ps.setTime(6, e.getEndTime() != null ? Time.valueOf(e.getEndTime()) : null);

            // ✅ Room info
            if (e.getRoomId() > 0) {
                ps.setInt(7, e.getRoomId());
            } else {
                ps.setNull(7, Types.INTEGER);
            }

            ps.setString(8, e.getVenue());
            ps.setInt(9, e.getCapacity());
            ps.setBoolean(10, e.isBudgetRequested());
            ps.setString(11, e.getBudgetStatus() != null ? e.getBudgetStatus() : "NONE");

            int rows = ps.executeUpdate();
            return rows > 0;

        } catch (SQLException ex) {
            ex.printStackTrace();
            System.err.println("❌ Failed to create event: " + ex.getMessage());
            return false;
        }
    }

    /** Check if a room is already booked for the given date/time */
    private static boolean isRoomBooked(int roomId, LocalDateTime eventDate) {
        String sql = "SELECT COUNT(*) FROM events WHERE room_id=? AND DATE(event_date)=?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, roomId);
            ps.setDate(2, Date.valueOf(eventDate.toLocalDate()));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return false;
    }

    /** Update an existing event */
    public static boolean updateEvent(Event e) {
        String sql = "UPDATE events SET title=?, event_date=?, venue=?, capacity=?, budget_requested=?, budget_status=? WHERE id=?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, e.getTitle());
            ps.setTimestamp(2, Timestamp.valueOf(e.getEventDate()));
            ps.setString(3, e.getVenue());
            ps.setInt(4, e.getCapacity());
            ps.setBoolean(5, e.isBudgetRequested());
            ps.setString(6, e.getBudgetStatus());
            ps.setInt(7, e.getId());

            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    /** Cancel event (mark as rejected or cancelled) */
    public static boolean cancelEvent(int eventId, boolean byLeader) {
        String reason = byLeader ? "Cancelled by Leader" : "Pending Admin Cancellation";
        String sql = "UPDATE events SET budget_status='REJECTED', description=? WHERE id=?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, reason);
            ps.setInt(2, eventId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    /** Get upcoming events (optionally by club) */
    public static List<Event> getUpcomingEvents(Integer clubId) {
        List<Event> list = new ArrayList<>();
        String sql = "SELECT e.*, c.name AS club_name FROM events e JOIN clubs c ON e.club_id=c.id";
        if (clubId != null) sql += " WHERE e.club_id=?";
        sql += " ORDER BY e.event_date DESC";

        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (clubId != null) ps.setInt(1, clubId);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Event e = new Event();
                e.setId(rs.getInt("id"));
                e.setClubId(rs.getInt("club_id"));
                e.setTitle(rs.getString("title"));
                e.setVenue(rs.getString("venue"));
                e.setCapacity(rs.getInt("capacity"));
                e.setBudgetStatus(rs.getString("budget_status"));
                e.setClubName(rs.getString("club_name"));
                Timestamp ts = rs.getTimestamp("event_date");
                if (ts != null) e.setEventDate(ts.toLocalDateTime());
                list.add(e);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    // ===============================
    // RSVP METHODS
    // ===============================

    public static boolean isUserRsvped(int eventId, int userId) {
        String sql = "SELECT COUNT(*) FROM event_rsvps WHERE event_id=? AND user_id=?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, eventId);
            ps.setInt(2, userId);
            ResultSet rs = ps.executeQuery();
            return rs.next() && rs.getInt(1) > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    public static boolean addRsvp(int eventId, int userId) {
        String sql = "INSERT INTO event_rsvps (event_id, user_id) VALUES (?, ?)";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, eventId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    public static boolean removeRsvp(int eventId, int userId) {
        String sql = "DELETE FROM event_rsvps WHERE event_id=? AND user_id=?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, eventId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    public static int getRsvpCount(int eventId) {
        String sql = "SELECT COUNT(*) FROM event_rsvps WHERE event_id=?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, eventId);
            ResultSet rs = ps.executeQuery();
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return 0;
        }
    }

    // ------------------------------------------------------------------
    // Update event financial report (used by leader submissions)
    // ------------------------------------------------------------------
    public static boolean updateEventReport(int eventId, double approved, double spent, String notes) {
        String sql = "UPDATE events SET approved_budget=?, actual_spent=?, notes=?, updated_at=NOW() WHERE id=?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, approved);
            ps.setDouble(2, spent);
            ps.setString(3, notes);
            ps.setInt(4, eventId);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    // ===============================
    // EVENT HISTORY
    // ===============================

    public static List<Event> getUserEventHistory(int userId) {
        List<Event> list = new ArrayList<>();
        String sql = """
            SELECT e.*, c.name AS club_name
            FROM events e
            JOIN event_rsvps r ON e.id = r.event_id
            JOIN clubs c ON e.club_id = c.id
            WHERE r.user_id = ?
            ORDER BY e.event_date DESC
        """;

        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Event e = new Event();
                e.setId(rs.getInt("id"));
                e.setTitle(rs.getString("title"));
                e.setClubName(rs.getString("club_name"));
                e.setVenue(rs.getString("venue"));
                e.setCapacity(rs.getInt("capacity"));
                e.setBudgetStatus(rs.getString("budget_status"));
                Timestamp ts = rs.getTimestamp("event_date");
                if (ts != null) e.setEventDate(ts.toLocalDateTime());
                list.add(e);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    public static boolean didUserAttend(int eventId, int userId) {
        String sql = "SELECT attended FROM event_rsvps WHERE event_id=? AND user_id=?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, eventId);
            ps.setInt(2, userId);
            ResultSet rs = ps.executeQuery();
            return rs.next() && rs.getBoolean("attended");
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    // METHODS REQUIRED BY DASHBOARD
    
    public static List<Event> getEventsForMember(int memberId) {
        return getUserEventHistory(memberId);
    }

    public static boolean hasAttended(int eventId, int memberId) {
        return didUserAttend(eventId, memberId);
    }

    // Get all events with approved budgets for a given club
    public static List<Event> getEventsForReport(int clubId) {
        List<Event> list = new ArrayList<>();
        String sql = """
            SELECT id, club_id, title, approved_budget, actual_spent, notes
            FROM events
            WHERE club_id = ? AND budget_status = 'APPROVED'
            ORDER BY event_date DESC
        """;
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, clubId);
            ResultSet rs = ps.executeQuery();

            while (rs.next()) {
                Event e = new Event();
                e.setId(rs.getInt("id"));
                e.setClubId(rs.getInt("club_id"));
                e.setTitle(rs.getString("title"));
                e.setApprovedBudget(rs.getDouble("approved_budget"));
                e.setActualSpent(rs.getDouble("actual_spent"));
                e.setNotes(rs.getString("notes"));
                list.add(e);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    // Add this method to EventDAO.java
    public static List<Event> getEventsByDateAndClub(String date, int clubId) {
        List<Event> events = new ArrayList<>();
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM events WHERE club_id=? AND DATE(event_date)=?")) {
            ps.setInt(1, clubId);
            ps.setString(2, date);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                Event e = new Event();
                e.setId(rs.getInt("id"));
                e.setTitle(rs.getString("title"));
                e.setVenue(rs.getString("venue"));
                e.setEventDate(rs.getTimestamp("event_date").toLocalDateTime());
                e.setBudgetStatus(rs.getString("budget_status"));
                events.add(e);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return events;
    }

    // ===============================
    // FINANCIAL REPORTS METHODS
    // ===============================

    /**
     * Update actual spent amount for a specific event
     */
    public static boolean updateActualSpent(String eventTitle, int clubId, double actualSpent) {
        String sql = "UPDATE events SET actual_spent = ?, updated_at = NOW() WHERE title = ? AND club_id = ?";
        
        try (Connection conn = DBManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setDouble(1, actualSpent);
            pstmt.setString(2, eventTitle);
            pstmt.setInt(3, clubId);
            
            int rowsAffected = pstmt.executeUpdate();
            System.out.println("✅ Database update - Rows affected: " + rowsAffected + " for event: " + eventTitle);
            return rowsAffected > 0;
            
        } catch (SQLException e) {
            System.err.println("❌ Error updating actual spent for event '" + eventTitle + "': " + e.getMessage());
            return false;
        }
    }

    /**
     * Get actual spent amount for a specific event by title and club
     */
    public static double getActualSpentByEventTitle(String eventTitle, int clubId) {
        String sql = "SELECT actual_spent FROM events WHERE title = ? AND club_id = ?";
        
        try (Connection conn = DBManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, eventTitle);
            pstmt.setInt(2, clubId);
            
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                double spent = rs.getDouble("actual_spent");
                System.out.println("✅ Retrieved actual spent for '" + eventTitle + "': R " + spent);
                return spent;
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Error getting actual spent for event '" + eventTitle + "': " + e.getMessage());
        }
        
        System.out.println("ℹ️ No actual spent found for event: " + eventTitle + ", returning 0.0");
        return 0.0;
    }

    /**
     * Get all approved budget events for financial reporting
     * This method combines event data with budget approval status
     */
    public static List<Event> getApprovedBudgetEvents(int clubId) {
        List<Event> approvedEvents = new ArrayList<>();
        String sql = """
            SELECT e.id, e.title, e.actual_spent, b.amount_requested as approved_budget
            FROM events e
            JOIN budgets b ON e.id = b.event_id
            WHERE e.club_id = ? AND b.status = 'APPROVED'
            ORDER BY e.event_date DESC
        """;
        
        try (Connection conn = DBManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, clubId);
            ResultSet rs = pstmt.executeQuery();
            
            while (rs.next()) {
                Event event = new Event();
                event.setId(rs.getInt("id"));
                event.setTitle(rs.getString("title"));
                event.setApprovedBudget(rs.getDouble("approved_budget"));
                event.setActualSpent(rs.getDouble("actual_spent"));
                approvedEvents.add(event);
            }
            
            System.out.println("✅ Retrieved " + approvedEvents.size() + " approved budget events for club " + clubId);
            
        } catch (SQLException e) {
            System.err.println("❌ Error getting approved budget events: " + e.getMessage());
        }
        
        return approvedEvents;
    }

    /**
     * Get financial summary for a club (totals for approved budget, actual spent, variance)
     */
    public static double[] getFinancialSummary(int clubId) {
        double[] summary = new double[3]; // [0]=totalApproved, [1]=totalSpent, [2]=totalVariance
        
        String sql = """
            SELECT 
                COALESCE(SUM(b.amount_requested), 0) as total_approved,
                COALESCE(SUM(e.actual_spent), 0) as total_spent
            FROM events e
            JOIN budgets b ON e.id = b.event_id
            WHERE e.club_id = ? AND b.status = 'APPROVED'
        """;
        
        try (Connection conn = DBManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setInt(1, clubId);
            ResultSet rs = pstmt.executeQuery();
            
            if (rs.next()) {
                summary[0] = rs.getDouble("total_approved");
                summary[1] = rs.getDouble("total_spent");
                summary[2] = summary[0] - summary[1];
            }
            
            System.out.println("✅ Financial summary - Approved: R " + summary[0] + 
                             ", Spent: R " + summary[1] + ", Variance: R " + summary[2]);
            
        } catch (SQLException e) {
            System.err.println("❌ Error getting financial summary: " + e.getMessage());
        }
        
        return summary;
    }

    /**
     * Check if an event exists and belongs to the specified club
     */
    public static boolean eventExists(String eventTitle, int clubId) {
        String sql = "SELECT COUNT(*) FROM events WHERE title = ? AND club_id = ?";
        
        try (Connection conn = DBManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            pstmt.setString(1, eventTitle);
            pstmt.setInt(2, clubId);
            
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
            
        } catch (SQLException e) {
            System.err.println("❌ Error checking if event exists: " + e.getMessage());
        }
        
        return false;
    }

    public static List<Event> getApprovedBudgetEventsForAllClubs() {
    List<Event> approvedEvents = new ArrayList<>();
    String sql = """
        SELECT e.id, e.title, e.approved_budget, e.actual_spent, c.name as club_name
        FROM events e
        JOIN clubs c ON e.club_id = c.id
        WHERE e.budget_status = 'APPROVED' OR e.status = 'APPROVED'
        ORDER BY c.name, e.title
    """;
    
    try (Connection conn = DBManager.getConnection();
         PreparedStatement pstmt = conn.prepareStatement(sql)) {
        
        ResultSet rs = pstmt.executeQuery();
        
        while (rs.next()) {
            Event event = new Event();
            event.setId(rs.getInt("id"));
            event.setTitle(rs.getString("title"));
            event.setApprovedBudget(rs.getDouble("approved_budget"));
            event.setActualSpent(rs.getDouble("actual_spent"));
            event.setClubName(rs.getString("club_name"));
            approvedEvents.add(event);
        }
        
    } catch (SQLException e) {
        System.err.println("❌ Error getting approved budget events for all clubs: " + e.getMessage());
    }
    
    return approvedEvents;
}
}