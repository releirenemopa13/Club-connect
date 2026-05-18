package clubconnect.db;

import java.sql.*;
import java.io.*;
import java.nio.file.*;

/**
 * DBManager - creates DB & tables if they don't exist, provides connection.
 * Replace DB_NAME with your real student name+number.
 */
public class DBManager {

    // Replace this with your student name + number
    public static final String DB_NAME = "Relebohile2333652";

    private static final String MYSQL_HOST = "localhost";
    private static final int MYSQL_PORT = 3306;
    private static final String MYSQL_ROOT_USER = "root";
    private static final String MYSQL_ROOT_PASS = "";

    private static final String JDBC = "jdbc:mysql://" + MYSQL_HOST + ":" + MYSQL_PORT + "/";

    // Call this on app start
    public static void initDatabase() {
        try (Connection conn = DriverManager.getConnection(JDBC, MYSQL_ROOT_USER, MYSQL_ROOT_PASS); Statement stmt = conn.createStatement()) {

            // 1) Create DB if not exist
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS `" + DB_NAME + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;");
            stmt.executeUpdate("USE `" + DB_NAME + "`;");

            // 2) Create tables - COMPLETE USERS TABLE WITH ALL FIELDS
            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS users ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "student_id VARCHAR(50) UNIQUE, "
                    + "fullname VARCHAR(100) NOT NULL, "
                    + "email VARCHAR(100) UNIQUE NOT NULL, "
                    + "password_hash VARCHAR(200) NOT NULL, "
                    + "profile_photo VARCHAR(500) NULL, "
                    + "role ENUM('ADMIN','LEADER','MEMBER') DEFAULT 'MEMBER', "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "reset_code VARCHAR(20) NULL, "
                    + "reset_code_expiry TIMESTAMP NULL, "
                    + "verification_code VARCHAR(20) NULL, "
                    + "email_verified BOOLEAN DEFAULT FALSE"
                    + ");"
            );

            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS clubs ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "name VARCHAR(150) NOT NULL, "
                    + "category VARCHAR(100), "
                    + "mission TEXT, "
                    + "status ENUM('PENDING','ACTIVE','ARCHIVED') DEFAULT 'PENDING', "
                    + "leader_user_id INT, "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "FOREIGN KEY (leader_user_id) REFERENCES users(id) ON DELETE SET NULL"
                    + ");"
            );

            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS discussions ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "club_id INT NOT NULL, "
                    + "user_id INT NOT NULL, "
                    + "message TEXT NOT NULL, "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "FOREIGN KEY (club_id) REFERENCES clubs(id) ON DELETE CASCADE, "
                    + "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE"
                    + ");"
            );

            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS memberships ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "club_id INT NOT NULL, "
                    + "user_id INT NOT NULL, "
                    + "status ENUM('PENDING','ACTIVE','ALUMNI','REJECTED') DEFAULT 'PENDING', "
                    + "applied_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "FOREIGN KEY (club_id) REFERENCES clubs(id) ON DELETE CASCADE, "
                    + "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE"
                    + ");"
            );

            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS rooms ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "name VARCHAR(100) UNIQUE NOT NULL, "
                    + "capacity INT, "
                    + "status VARCHAR(20) DEFAULT 'Available'"
                    + ");"
            );

            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS events ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "club_id INT NOT NULL, "
                    + "title VARCHAR(200), "
                    + "description TEXT, "
                    + "event_date DATETIME, "
                    + "start_time TIME, "
                    + "end_time TIME, "
                    + "room_id INT, "
                    + "venue VARCHAR(150), "
                    + "capacity INT DEFAULT 0, "
                    + "budget_requested BOOLEAN DEFAULT FALSE, "
                    + "budget_status ENUM('NONE','PENDING','APPROVED','REJECTED') DEFAULT 'NONE', "
                    + "approved_budget DOUBLE DEFAULT 0, "
                    + "actual_spent DOUBLE DEFAULT 0, "
                    + "notes TEXT, "
                    + "rejection_reason TEXT NULL, "
                    + "status ENUM('DRAFT','SCHEDULED','CANCELLED','COMPLETED') DEFAULT 'DRAFT', "
                    + // ← ADD THIS LINE
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "FOREIGN KEY (club_id) REFERENCES clubs(id) ON DELETE CASCADE, "
                    + "FOREIGN KEY (room_id) REFERENCES rooms(id)"
                    + ");"
            );

            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS event_rsvps ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "event_id INT NOT NULL, "
                    + "user_id INT NOT NULL, "
                    + "status ENUM('GOING','INTERESTED','NOT_GOING') DEFAULT 'INTERESTED', "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE, "
                    + "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE"
                    + ");"
            );

            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS attendance ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "event_id INT NOT NULL, "
                    + "user_id INT NOT NULL, "
                    + "status ENUM('ABSENT','PRESENT') DEFAULT 'ABSENT', "
                    + "checked_in_at TIMESTAMP NULL, "
                    + "FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE, "
                    + "FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE"
                    + ");"
            );

            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS budgets ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "club_id INT NOT NULL, "
                    + "event_id INT NOT NULL, "
                    + "amount_requested DECIMAL(10,2) NOT NULL, "
                    + "reason TEXT, "
                    + "status ENUM('PENDING','APPROVED','REJECTED','CANCELLED') DEFAULT 'PENDING', "
                    + "rejection_reason TEXT, "
                    + "reviewed_by INT NULL, "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
                    + "updated_at TIMESTAMP NULL ON UPDATE CURRENT_TIMESTAMP, "
                    + "FOREIGN KEY (club_id) REFERENCES clubs(id) ON DELETE CASCADE, "
                    + "FOREIGN KEY (event_id) REFERENCES events(id) ON DELETE CASCADE, "
                    + "FOREIGN KEY (reviewed_by) REFERENCES users(id) ON DELETE SET NULL"
                    + ");"
            );

            stmt.executeUpdate(
                    "CREATE TABLE IF NOT EXISTS notifications ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY, "
                    + "club_id INT NULL, "
                    + "message TEXT, "
                    + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP"
                    + ");"
            );

            System.out.println("✅ Database and tables created/verified: " + DB_NAME);

            // 3) Seed custom rooms
            seedCustomRooms(conn);

            // 4) Optionally import sample users
            try (ResultSet rs = stmt.executeQuery("SELECT COUNT(*) AS cnt FROM users")) {
                if (rs.next() && rs.getInt("cnt") == 0) {
                    importSampleUsers(conn);
                }
            } catch (Exception e) {
                // ignore
            }

            // 5) Add missing columns to users table if they don't exist
            addMissingColumnsToUsers(conn);

        } catch (SQLException ex) {
            ex.printStackTrace();
            System.err.println("❌ DB init failed. Check MySQL server and root credentials.");
            System.exit(1);
        }
    }

    /**
     * Add missing columns to users table if they don't exist
     */
    private static void addMissingColumnsToUsers(Connection conn) {
        try {
            String[] columnsToAdd = {
                "reset_code VARCHAR(20) NULL",
                "reset_code_expiry TIMESTAMP NULL",
                "verification_code VARCHAR(20) NULL",
                "email_verified BOOLEAN DEFAULT FALSE"
            };

            String[] columnNames = {"reset_code", "reset_code_expiry", "verification_code", "email_verified"};

            DatabaseMetaData meta = conn.getMetaData();

            for (int i = 0; i < columnsToAdd.length; i++) {
                ResultSet columns = meta.getColumns(null, null, "users", columnNames[i]);
                if (!columns.next()) {
                    // Column doesn't exist, add it
                    try (Statement stmt = conn.createStatement()) {
                        stmt.executeUpdate("ALTER TABLE users ADD COLUMN " + columnsToAdd[i]);
                        System.out.println("✅ Added " + columnNames[i] + " column to users table");
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("❌ Failed to check/add missing columns: " + e.getMessage());
        }
    }

    /**
     * Inserts custom rooms if none exist
     */
    private static void seedCustomRooms(Connection conn) {
        try (Statement st = conn.createStatement()) {
            ResultSet rs = st.executeQuery("SELECT COUNT(*) AS c FROM rooms");
            if (rs.next() && rs.getInt("c") == 0) {
                System.out.println("Seeding custom rooms...");
                st.executeUpdate("INSERT INTO rooms (name, capacity) VALUES "
                        + "('SRC Hall', 400), "
                        + "('Level 1 R2', 200), "
                        + "('Football Ground', 60), "
                        + "('Level 2 R3', 60), "
                        + "('Sports Hall', 500)");
                System.out.println("✅ Custom rooms added successfully");
            }
        } catch (SQLException e) {
            System.err.println("Room seeding failed: " + e.getMessage());
        }
    }

    private static void importSampleUsers(Connection conn) {
        Path p = Paths.get("resources/sample_data/users.csv");
        if (!Files.exists(p)) {
            System.out.println("No sample users.csv found to import.");
            return;
        }
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO users (student_id, fullname, email, password_hash, role) VALUES (?, ?, ?, ?, ?)")) {

            for (String line : Files.readAllLines(p)) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length < 4) {
                    continue;
                }
                String studentId = parts[0].trim();
                String name = parts[1].trim();
                String email = parts[2].trim();
                String plainPass = parts[3].trim();
                String role = parts.length >= 5 ? parts[4].trim().toUpperCase() : "MEMBER";

                String hash = org.mindrot.jbcrypt.BCrypt.hashpw(plainPass, org.mindrot.jbcrypt.BCrypt.gensalt());
                ps.setString(1, studentId.isEmpty() ? null : studentId);
                ps.setString(2, name);
                ps.setString(3, email);
                ps.setString(4, hash);
                ps.setString(5, role);
                ps.addBatch();
            }
            ps.executeBatch();
            System.out.println("Imported sample users from CSV.");
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    // Get connection
    public static Connection getConnection() throws SQLException {
        String url = JDBC + DB_NAME + "?serverTimezone=UTC&useSSL=false";
        return DriverManager.getConnection(url, MYSQL_ROOT_USER, MYSQL_ROOT_PASS);
    }

    // Load MySQL driver
    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
            System.err.println("❌ MySQL JDBC Driver not found - add mysql-connector JAR to libs/");
            System.exit(1);
        }
    }
}
