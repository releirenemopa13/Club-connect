package clubconnect.dao;

import clubconnect.db.DBManager;
import clubconnect.model.Room;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Handles all Room-related operations:
 * - Retrieve rooms
 * - Add rooms
 * - Check availability and detect conflicts
 */
public class RoomDAO {

    // ✅ Create "rooms" table if not exists
    public static void ensureTableExists() {
        try (Connection conn = DBManager.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS rooms (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    name VARCHAR(100) UNIQUE NOT NULL,
                    capacity INT NOT NULL,
                    status VARCHAR(20) DEFAULT 'Available'
                )
            """);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    // ✅ Retrieve all rooms
    public static List<Room> getAllRooms() {
        ensureTableExists();
        List<Room> rooms = new ArrayList<>();
        String sql = "SELECT * FROM rooms ORDER BY name ASC";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rooms.add(new Room(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getInt("capacity"),
                        rs.getString("status")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return rooms;
    }

    // ✅ Add a new room
    public static boolean addRoom(String name, int capacity) {
        ensureTableExists();
        String sql = "INSERT INTO rooms (name, capacity) VALUES (?, ?)";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ps.setInt(2, capacity);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    // ✅ Check if a room is available (no conflicts)
    public static boolean isRoomAvailable(int roomId, String date, String start, String end) {
        String sql = """
            SELECT COUNT(*) 
            FROM events 
            WHERE room_id = ? AND DATE(event_date) = ?
            AND ((TIME(event_date) <= ? AND ADDTIME(TIME(event_date), '02:00:00') > ?)
              OR (TIME(event_date) < ? AND ADDTIME(TIME(event_date), '02:00:00') >= ?))
        """;
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            ps.setString(2, date);
            ps.setString(3, start);
            ps.setString(4, start);
            ps.setString(5, end);
            ps.setString(6, end);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) == 0; // no conflicts
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    // ✅ Suggest all available rooms for a given timeslot
    public static List<Room> getAvailableRooms(String date, String start, String end) {
        List<Room> available = new ArrayList<>();
        for (Room r : getAllRooms()) {
            if (isRoomAvailable(r.getId(), date, start, end)) {
                available.add(r);
            }
        }
        return available;
    }

    // ✅ Optional: remove a room
    public static boolean deleteRoom(int id) {
        String sql = "DELETE FROM rooms WHERE id = ?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
