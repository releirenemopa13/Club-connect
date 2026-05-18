package clubconnect.model;

import java.sql.Timestamp;

public class User {
    private int id;
    private String studentId;
    private String fullname;
    private String email;
    private String password;
    private String passwordHash; // Added for compatibility with DAO
    private String profilePhoto;  // CHANGED: from photoPath to profilePhoto
    private String role;
    private Timestamp createdAt;  // Added for compatibility

    public User() {}  // For DAO

    // Constructor used in UserDAO.login() - UPDATED with profilePhoto
    public User(int id, String studentId, String fullname, String email, String role) {
        this.id = id;
        this.studentId = studentId;
        this.fullname = fullname;
        this.email = email;
        this.role = role;
    }

    // Constructor with profilePhoto - NEW
    public User(int id, String studentId, String fullname, String email, String role, String profilePhoto) {
        this.id = id;
        this.studentId = studentId;
        this.fullname = fullname;
        this.email = email;
        this.role = role;
        this.profilePhoto = profilePhoto;
    }

    // Alternative constructor
    public User(String studentId, String fullname, String email, String password, String role) {
        this.studentId = studentId;
        this.fullname = fullname;
        this.email = email;
        this.password = password;
        this.role = role;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }

    public String getFullname() { return fullname; }
    public void setFullname(String fullname) { this.fullname = fullname; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getProfilePhoto() { return profilePhoto; }  // CHANGED: from getPhotoPath
    public void setProfilePhoto(String profilePhoto) { this.profilePhoto = profilePhoto; }  // CHANGED: from setPhotoPath

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    // For backward compatibility - you can remove these once everything is updated
    public String getPhotoPath() { return profilePhoto; }
    public void setPhotoPath(String photoPath) { this.profilePhoto = photoPath; }
}