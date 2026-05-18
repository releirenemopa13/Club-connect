package clubconnect.dao;

import clubconnect.db.DBManager;
import clubconnect.model.User;
import clubconnect.util.EmailService;
import java.sql.*;
import java.util.*;
import org.mindrot.jbcrypt.BCrypt;

/**
 * UserDAO - Handles all user-related database operations.
 * Supports login, registration, password reset, and admin user search.
 */
public class UserDAO {

    private static final String SELECT_USER_BY_EMAIL = "SELECT id, student_id, fullname, email, password_hash, profile_photo, role FROM users WHERE email = ?";
    private static final String INSERT_USER = "INSERT INTO users (student_id, fullname, email, password_hash, role) VALUES (?,?,?,?,?)";
    private static final String SELECT_USER_BY_EMAIL_FOR_RESET = "SELECT id FROM users WHERE email = ?";
    private static final String UPDATE_PASSWORD = "UPDATE users SET password_hash = ? WHERE email = ?";
    private static final String SELECT_USERS_BY_KEYWORD = "SELECT id, student_id, fullname, email, profile_photo, role FROM users WHERE fullname LIKE ? OR email LIKE ?";
    private static final String SELECT_USERS_BY_ROLE = "SELECT id, fullname, email, profile_photo, role FROM users WHERE role=?";
    private static final String SELECT_ALL_USERS = "SELECT id, fullname, role, profile_photo FROM users ORDER BY fullname ASC";
    private static final String STORE_RESET_CODE = "UPDATE users SET reset_code = ?, reset_code_expiry = DATE_ADD(NOW(), INTERVAL 15 MINUTE) WHERE email = ?";
    private static final String VERIFY_RESET_CODE = "SELECT reset_code FROM users WHERE email = ? AND reset_code_expiry > NOW()";
    private static final String STORE_VERIFICATION_CODE = "UPDATE users SET verification_code = ? WHERE email = ?";

    // Email service variables
    private static EmailService emailService;
    private static boolean emailEnabled = false;
    
    /**
     * Initialize email service
     */
    public static void initializeEmailService(String host, int port, String username, String password) {
        try {
            emailService = new EmailService(host, port, username, password, true);
            emailEnabled = true;
            System.out.println("Email service initialized successfully");
        } catch (Exception e) {
            System.err.println("Failed to initialize email service: " + e.getMessage());
            emailEnabled = false;
        }
    }
    
    /**
     * For Gmail convenience
     */
    public static void initializeGmailService(String email, String appPassword) {
        initializeEmailService("smtp.gmail.com", 587, email, appPassword);
    }

    /**
     * Attempt login by email + password.
     * @return User object if successful, null if failed
     */
    public static User login(String email, String password) {
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_USER_BY_EMAIL)) {

            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String hash = rs.getString("password_hash");
                    if (BCrypt.checkpw(password, hash)) {
                        return new User(
                                rs.getInt("id"),
                                rs.getString("student_id"),
                                rs.getString("fullname"),
                                rs.getString("email"),
                                rs.getString("role"),
                                rs.getString("profile_photo")  // Added profile photo
                        );
                    }
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return null;
    }

    /**
     * Register a new user with email verification.
     * @return true if successful
     */
    public static boolean createUser(String studentId, String fullname, String email, String plainPassword, String role) {
        String hash = BCrypt.hashpw(plainPassword, BCrypt.gensalt());
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(INSERT_USER)) {
            ps.setString(1, studentId);
            ps.setString(2, fullname);
            ps.setString(3, email);
            ps.setString(4, hash);
            ps.setString(5, role);
            ps.executeUpdate();
            
            // Send verification email after successful registration
            String verificationCode = String.valueOf((int)(Math.random() * 900000) + 100000);
            sendVerificationCode(email, verificationCode);
            
            return true;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    /**
     * Generate a temporary reset code for password reset and send via email.
     */
    public static String generateResetCode(String email) {
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_USER_BY_EMAIL_FOR_RESET)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    // Generate a random code
                    String resetCode = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                    
                    // Store the reset code in database
                    if (!storeResetCode(email, resetCode)) {
                        return null;
                    }
                    
                    // Send email with reset code if email service is enabled
                    if (emailEnabled) {
                        String subject = "ClubConnect - Password Reset Code";
                        String body = "Your password reset code is: " + resetCode + 
                                     "\n\nThis code will expire in 15 minutes." +
                                     "\n\nIf you didn't request this reset, please ignore this email.";
                        
                        boolean emailSent = emailService.sendEmail(email, subject, body);
                        
                        if (emailSent) {
                            return "Email sent successfully! Check your inbox for the reset code.";
                        } else {
                            return "Failed to send email. Please try again later.";
                        }
                    } else {
                        // Fallback to returning the code directly if email service is not configured
                        return resetCode;
                    }
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return null;
    }

    /**
     * Send verification code for email verification
     */
    public static boolean sendVerificationCode(String email, String verificationCode) {
        if (!emailEnabled) {
            System.out.println("Email service not enabled. Verification code: " + verificationCode);
            // Store verification code even if email is not enabled
            storeVerificationCode(email, verificationCode);
            return true; // Return true for development purposes
        }
        
        String subject = "ClubConnect - Email Verification";
        String body = "Your verification code is: " + verificationCode + 
                     "\n\nPlease enter this code to complete your registration." +
                     "\n\nThis code will expire in 15 minutes.";
        
        boolean emailSent = emailService.sendEmail(email, subject, body);
        
        if (emailSent) {
            // Store verification code in database
            storeVerificationCode(email, verificationCode);
        }
        
        return emailSent;
    }

    /**
     * Store reset code in database
     */
    private static boolean storeResetCode(String email, String resetCode) {
        try (Connection conn = DBManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(STORE_RESET_CODE)) {
            pstmt.setString(1, resetCode);
            pstmt.setString(2, email);
            int rows = pstmt.executeUpdate();
            return rows > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Store verification code in database
     */
    private static void storeVerificationCode(String email, String verificationCode) {
        try (Connection conn = DBManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(STORE_VERIFICATION_CODE)) {
            pstmt.setString(1, verificationCode);
            pstmt.setString(2, email);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * Verify reset code from database
     */
    public static boolean verifyResetCode(String email, String code) {
        try (Connection conn = DBManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(VERIFY_RESET_CODE)) {
            pstmt.setString(1, email);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                String storedCode = rs.getString("reset_code");
                return storedCode != null && storedCode.equals(code);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Reset a user's password.
     */
    public static boolean resetPassword(String email, String newPassword) {
        String hash = BCrypt.hashpw(newPassword, BCrypt.gensalt());
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(UPDATE_PASSWORD)) {
            ps.setString(1, hash);
            ps.setString(2, email);
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
            return false;
        }
    }

    /**
     * Search users by name or email (for Admin Dashboard).
     */
    public static List<User> searchUsers(String keyword) {
        List<User> list = new ArrayList<>();
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_USERS_BY_KEYWORD)) {
            String like = "%" + keyword + "%";
            ps.setString(1, like);
            ps.setString(2, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new User(
                            rs.getInt("id"),
                            rs.getString("student_id"),
                            rs.getString("fullname"),
                            rs.getString("email"),
                            rs.getString("role"),
                            rs.getString("profile_photo")
                    ));
                }
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    /**
     * Get users by role (e.g. "LEADER", "MEMBER", "ADMIN").
     */
    public static List<User> getUsersByRole(String role) {
        List<User> list = new ArrayList<>();
        try (Connection con = DBManager.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT_USERS_BY_ROLE)) {
            ps.setString(1, role);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new User(
                            rs.getInt("id"),
                            null, // No student_id in this result set
                            rs.getString("fullname"),
                            rs.getString("email"),
                            rs.getString("role"),
                            rs.getString("profile_photo")
                    ));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    /**
     * ✅ Get all users (used for dropdown in Manage Clubs tab).
     * Returns all users (leaders, members, admins) with their current roles.
     */
    public static List<User> getAllUsers() {
        List<User> list = new ArrayList<>();
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(SELECT_ALL_USERS);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(new User(
                        rs.getInt("id"),
                        null, // No student_id in this result set
                        rs.getString("fullname"),
                        null, // No email in this result set
                        rs.getString("role"),
                        rs.getString("profile_photo")
                ));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    public static boolean updateUserProfile(int userId, String fullname, String email) {
        String sql = "UPDATE users SET fullname = ?, email = ? WHERE id = ?";
        try (Connection con = DBManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, fullname);
            ps.setString(2, email);
            ps.setInt(3, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean updateUserProfile(int userId, String fullname, String email, String plainPassword) {
        String hash = BCrypt.hashpw(plainPassword, BCrypt.gensalt());
        String sql = "UPDATE users SET fullname = ?, email = ?, password_hash = ? WHERE id = ?";
        try (Connection con = DBManager.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, fullname);
            ps.setString(2, email);
            ps.setString(3, hash);
            ps.setInt(4, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean updateProfile(int userId, String newName, String newEmail) {
        String sql = "UPDATE users SET fullname = ?, email = ? WHERE id = ?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newName);
            ps.setString(2, newEmail);
            ps.setInt(3, userId);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean updatePassword(int userId, String oldPass, String newPass) {
        // First verify the old password
        String checkSql = "SELECT password_hash FROM users WHERE id = ?";
        String updateSql = "UPDATE users SET password_hash = ? WHERE id = ?";

        try (Connection conn = DBManager.getConnection();
             PreparedStatement psCheck = conn.prepareStatement(checkSql)) {

            psCheck.setInt(1, userId);
            ResultSet rs = psCheck.executeQuery();
            if (rs.next()) {
                String currentHash = rs.getString("password_hash");
                if (!BCrypt.checkpw(oldPass, currentHash)) {
                    return false; // wrong old password
                }
            } else {
                return false;
            }

            // Update with new password
            String newHash = BCrypt.hashpw(newPass, BCrypt.gensalt());
            try (PreparedStatement psUpdate = conn.prepareStatement(updateSql)) {
                psUpdate.setString(1, newHash);
                psUpdate.setInt(2, userId);
                return psUpdate.executeUpdate() > 0;
            }

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
    
    // Update user profile photo - SINGLE METHOD (removed duplicates)
    public static boolean updateUserPhoto(int userId, String photoPath) {
        String sql = "UPDATE users SET profile_photo = ? WHERE id = ?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setString(1, photoPath);
            ps.setInt(2, userId);
            
            int rows = ps.executeUpdate();
            return rows > 0;
            
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
    
    // Get user profile photo path
    public static String getUserPhotoPath(int userId) {
        String sql = "SELECT profile_photo FROM users WHERE id = ?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            
            if (rs.next()) {
                return rs.getString("profile_photo");
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
    
    // Update the getUserById method to include profile photo
    public static User getUserById(int id) {
        String sql = "SELECT id, student_id, fullname, email, password_hash, profile_photo, role, created_at " +
                     "FROM users WHERE id = ?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            
            if (rs.next()) {
                User user = new User();
                user.setId(rs.getInt("id"));
                user.setStudentId(rs.getString("student_id"));
                user.setFullname(rs.getString("fullname"));
                user.setEmail(rs.getString("email"));
                user.setPasswordHash(rs.getString("password_hash"));
                user.setProfilePhoto(rs.getString("profile_photo")); // NEW
                user.setRole(rs.getString("role"));
                user.setCreatedAt(rs.getTimestamp("created_at"));
                return user;
            }
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }
    
    /**
     * Check if email exists in database
     */
    private static boolean emailExists(String email) {
        String sql = "SELECT COUNT(*) FROM users WHERE email = ?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, email);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}