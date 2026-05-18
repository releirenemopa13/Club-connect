package clubconnect.dao;

import clubconnect.db.DBManager;
import clubconnect.model.EventReport;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class EventReportDAO {

    public static List<EventReport> getReportsByClub(int clubId) {
        List<EventReport> list = new ArrayList<>();
        String sql = """
            SELECT e.id, e.name, e.approved_budget, e.actual_spent, e.notes,
                   (e.actual_spent - e.approved_budget) AS diff,
                   CASE WHEN e.approved_budget > 0 
                        THEN ROUND((e.actual_spent / e.approved_budget) * 100, 2)
                        ELSE 0 END AS percent_used
            FROM events e
            WHERE e.club_id = ?
            ORDER BY e.event_date DESC
        """;

        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clubId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                EventReport r = new EventReport();
                r.setEventId(rs.getInt("id"));
                r.setEventName(rs.getString("name"));
                r.setApprovedBudget(rs.getDouble("approved_budget"));
                r.setActualSpent(rs.getDouble("actual_spent"));
                r.setDifference(rs.getDouble("diff"));
                r.setPercentUsed(rs.getDouble("percent_used"));
                r.setNotes(rs.getString("notes"));
                list.add(r);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }
}
