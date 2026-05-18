package clubconnect.ui;

import clubconnect.dao.ClubDAO;
import clubconnect.dao.DiscussionDAO;
import clubconnect.dao.EventDAO;
import clubconnect.dao.MembershipDAO;
import clubconnect.dao.NotificationDAO;
import clubconnect.dao.UserDAO;
import clubconnect.db.DBManager;
import clubconnect.model.Club;
import clubconnect.model.Discussion;
import clubconnect.model.Event;
import clubconnect.model.Notification;
import clubconnect.model.User;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.io.File;
import java.io.FileWriter;
import java.sql.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import org.mindrot.jbcrypt.BCrypt;
import javax.swing.Timer;

/**
 * MemberDashboardPanel - Enhanced with profile photo, theme toggle, and modern UI
 */
public class MemberDashboardPanel extends JPanel {
    private final User member;
    private JPanel sidebarPanel;
    private JPanel contentPanel;
    private CardLayout contentLayout;
    
    // Current panels
    private ClubsPanel clubsPanel;
    private EventsPanel eventsPanel;
    private NotificationsPanel notificationsPanel;
    private ProfilePanel profilePanel;
    private DiscussionPanel discussionPanel;
    
    // Theme management
    private boolean darkMode = false;
    private static final Color LIGHT_SIDEBAR_BG = new Color(248, 249, 250);
    private static final Color DARK_SIDEBAR_BG = new Color(30, 30, 30);
    private static final Color LIGHT_CONTENT_BG = new Color(255, 255, 255);
    private static final Color DARK_CONTENT_BG = new Color(45, 45, 45);
    private static final Color ACCENT_COLOR = new Color(59, 130, 246);
    private static final Color LIGHT_HOVER_COLOR = new Color(229, 231, 235);
    private static final Color DARK_HOVER_COLOR = new Color(60, 60, 60);
    private static final Color HEADER_BG = new Color(15, 15, 15);
    
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public MemberDashboardPanel(User member) {
        this.member = member;
        initializeUI();
    }

    private void initializeUI() {
        setLayout(new BorderLayout());
        setBackground(LIGHT_CONTENT_BG);
        
        // Create header, sidebar and content area
        createHeader();
        createSidebar();
        createContentArea();
        
        // Add components to main panel
        add(contentPanel, BorderLayout.CENTER);
        
        // Load initial data
        loadInitialData();
    }

    private void createHeader() {
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(HEADER_BG);
        headerPanel.setBorder(new EmptyBorder(15, 25, 15, 25));
        headerPanel.setPreferredSize(new Dimension(getWidth(), 70));

        // Welcome message
        JLabel welcomeLabel = new JLabel("Welcome back, " + member.getFullname() + "! 👋");
        welcomeLabel.setForeground(Color.WHITE);
        welcomeLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        headerPanel.add(welcomeLabel, BorderLayout.WEST);

        // Theme toggle on the right
        JPanel themePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        themePanel.setOpaque(false);
        
        JLabel themeLabel = new JLabel(darkMode ? "☀️ Light Mode" : "🌙 Dark Mode");
        themeLabel.setForeground(Color.WHITE);
        themeLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
        
        JToggleButton themeToggle = new JToggleButton();
        themeToggle.setPreferredSize(new Dimension(50, 25));
        themeToggle.setSelected(darkMode);
        themeToggle.addActionListener(e -> toggleTheme());
        
        themePanel.add(themeLabel);
        themePanel.add(themeToggle);
        headerPanel.add(themePanel, BorderLayout.EAST);

        add(headerPanel, BorderLayout.NORTH);
    }

    private void createSidebar() {
        sidebarPanel = new JPanel();
        sidebarPanel.setLayout(new BorderLayout());
        sidebarPanel.setPreferredSize(new Dimension(300, getHeight()));
        sidebarPanel.setBackground(LIGHT_SIDEBAR_BG);
        sidebarPanel.setBorder(new CompoundBorder(
            new MatteBorder(0, 0, 0, 1, new Color(226, 232, 240)),
            new EmptyBorder(20, 20, 20, 20)
        ));

        // Profile section with circular photo
        JPanel profileSection = createProfileSection();
        sidebarPanel.add(profileSection, BorderLayout.NORTH);

        // Navigation buttons
        JPanel navPanel = new JPanel();
        navPanel.setLayout(new BoxLayout(navPanel, BoxLayout.Y_AXIS));
        navPanel.setOpaque(false);
        navPanel.setBorder(new EmptyBorder(30, 0, 0, 0));

        String[] navItems = {
            "🏠 Clubs & Membership",
            "📅 Events & RSVP", 
            "🔔 Notifications",
            "💬 Discussion Board",
            "📊 Event History"
        };

        for (String item : navItems) {
            JButton navButton = createNavButton(item);
            navButton.addActionListener(new NavButtonListener(item));
            navPanel.add(navButton);
            navPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        }

        // Add flexible space and logout button
        navPanel.add(Box.createVerticalGlue());
        
        JButton logoutBtn = createLogoutButton();
        navPanel.add(logoutBtn);

        JScrollPane navScroll = new JScrollPane(navPanel);
        navScroll.setBorder(null);
        navScroll.setOpaque(false);
        navScroll.getViewport().setOpaque(false);
        navScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        
        sidebarPanel.add(navScroll, BorderLayout.CENTER);

        // Add sidebar to main layout (west)
        add(sidebarPanel, BorderLayout.WEST);
    }

    private JPanel createProfileSection() {
    JPanel profilePanel = new JPanel();
    profilePanel.setLayout(new BoxLayout(profilePanel, BoxLayout.Y_AXIS));
    profilePanel.setOpaque(false);
    profilePanel.setAlignmentX(Component.CENTER_ALIGNMENT);  // Changed to center

    // Circular photo with upload functionality
    JPanel photoPanel = new JPanel() {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            int size = Math.min(getWidth(), getHeight()) - 10;
            int x = (getWidth() - size) / 2;
            int y = (getHeight() - size) / 2;
            
            // Check if user has a profile photo and file exists
            if (member.getProfilePhoto() != null && !member.getProfilePhoto().isEmpty()) {
                File photoFile = new File(member.getProfilePhoto());
                if (photoFile.exists()) {
                    try {
                        // Load and draw the actual photo
                        ImageIcon photoIcon = new ImageIcon(member.getProfilePhoto());
                        Image img = photoIcon.getImage();
                        
                        // Create a circular clip for the image
                        Shape circle = new Ellipse2D.Double(x, y, size, size);
                        g2.setClip(circle);
                        
                        // Draw the image scaled to fit the circle
                        g2.drawImage(img, x, y, size, size, this);
                        
                        // Draw a border around the circle
                        g2.setClip(null);
                        g2.setColor(ACCENT_COLOR);
                        g2.setStroke(new BasicStroke(2));
                        g2.draw(circle);
                        return;
                        
                    } catch (Exception e) {
                        System.err.println("Error loading profile photo: " + e.getMessage());
                        // Fall through to default avatar
                    }
                }
            }
            
            // Draw default avatar if no photo or photo failed to load
            drawDefaultAvatar(g2, x, y, size);
        }
        
        private void drawDefaultAvatar(Graphics2D g2, int x, int y, int size) {
            // Draw circle background
            g2.setColor(ACCENT_COLOR);
            g2.fill(new Ellipse2D.Double(x, y, size, size));
            
            // Draw border
            g2.setColor(ACCENT_COLOR.darker());
            g2.setStroke(new BasicStroke(2));
            g2.draw(new Ellipse2D.Double(x, y, size, size));
            
            // Draw initial
            g2.setColor(Color.WHITE);
            g2.setFont(new Font("SansSerif", Font.BOLD, 24));
            String initial = member.getFullname() != null && !member.getFullname().isEmpty() 
                ? member.getFullname().substring(0, 1).toUpperCase() 
                : "?";
            FontMetrics fm = g2.getFontMetrics();
            int textX = x + (size - fm.stringWidth(initial)) / 2;
            int textY = y + ((size - fm.getHeight()) / 2) + fm.getAscent();
            g2.drawString(initial, textX, textY);
        }
    };
    
    photoPanel.setPreferredSize(new Dimension(120, 120));  // Increased size
    photoPanel.setMaximumSize(new Dimension(120, 120));    // Increased size
    photoPanel.setCursor(new Cursor(Cursor.HAND_CURSOR));
    photoPanel.addMouseListener(new MouseAdapter() {
        public void mouseClicked(MouseEvent e) {
            uploadProfilePhoto();
        }
        
        public void mouseEntered(MouseEvent e) {
            photoPanel.setToolTipText("Click to change profile photo");
        }
    });

    // User info
    JLabel nameLabel = new JLabel(member.getFullname());
    nameLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
    nameLabel.setForeground(new Color(31, 41, 55));
    nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);  // Centered

    JLabel emailLabel = new JLabel(member.getEmail());
    emailLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
    emailLabel.setForeground(new Color(107, 114, 128));
    emailLabel.setAlignmentX(Component.CENTER_ALIGNMENT);  // Centered

    JLabel roleLabel = new JLabel("Member");
    roleLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
    roleLabel.setForeground(ACCENT_COLOR);
    roleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);  // Centered

    // Edit profile button
    JButton editProfileBtn = new JButton("✏️ Edit Profile");
    editProfileBtn.setAlignmentX(Component.CENTER_ALIGNMENT);  // Centered
    editProfileBtn.setMaximumSize(new Dimension(120, 30));
    editProfileBtn.setFont(new Font("SansSerif", Font.PLAIN, 12));
    editProfileBtn.setBackground(ACCENT_COLOR);
    editProfileBtn.setForeground(Color.WHITE);
    editProfileBtn.setFocusPainted(false);
    editProfileBtn.setBorder(new EmptyBorder(5, 10, 5, 10));
    editProfileBtn.addActionListener(e -> showProfileEditor());

    // Layout
    profilePanel.add(photoPanel);
    profilePanel.add(Box.createRigidArea(new Dimension(0, 10)));
    profilePanel.add(nameLabel);
    profilePanel.add(Box.createRigidArea(new Dimension(0, 5)));
    profilePanel.add(emailLabel);
    profilePanel.add(Box.createRigidArea(new Dimension(0, 3)));
    profilePanel.add(roleLabel);
    profilePanel.add(Box.createRigidArea(new Dimension(0, 15)));
    profilePanel.add(editProfileBtn);

    return profilePanel;
}

    private JButton createNavButton(String text) {
        JButton button = new JButton(text);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(260, 50));
        button.setPreferredSize(new Dimension(260, 50));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFont(new Font("SansSerif", Font.PLAIN, 14));
        button.setForeground(new Color(75, 85, 99));
        button.setBackground(LIGHT_SIDEBAR_BG);
        button.setBorder(new EmptyBorder(12, 20, 12, 20));
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        // Hover effects
        button.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                button.setBackground(darkMode ? DARK_HOVER_COLOR : LIGHT_HOVER_COLOR);
                button.setForeground(ACCENT_COLOR);
            }
            public void mouseExited(MouseEvent e) {
                button.setBackground(darkMode ? DARK_SIDEBAR_BG : LIGHT_SIDEBAR_BG);
                button.setForeground(darkMode ? Color.WHITE : new Color(75, 85, 99));
            }
        });

        return button;
    }

    private JButton createLogoutButton() {
    JButton button = new JButton("🚪 Logout");
    button.setAlignmentX(Component.LEFT_ALIGNMENT);
    button.setMaximumSize(new Dimension(260, 45));
    button.setPreferredSize(new Dimension(260, 45));
    button.setHorizontalAlignment(SwingConstants.LEFT);
    button.setFont(new Font("SansSerif", Font.BOLD, 14));
    button.setForeground(new Color(220, 38, 38));
    button.setBackground(LIGHT_SIDEBAR_BG);
    button.setBorder(new CompoundBorder(
        new MatteBorder(1, 0, 0, 0, new Color(229, 231, 235)),
        new EmptyBorder(12, 20, 12, 20)
    ));
    button.setFocusPainted(false);
    button.setCursor(new Cursor(Cursor.HAND_CURSOR));

    button.addMouseListener(new MouseAdapter() {
        public void mouseEntered(MouseEvent e) {
            button.setBackground(new Color(254, 226, 226));
        }
        public void mouseExited(MouseEvent e) {
            button.setBackground(LIGHT_SIDEBAR_BG);
        }
    });

    button.addActionListener(e -> performLogout());
    return button;
}

private void performLogout() {
    int confirm = JOptionPane.showConfirmDialog(
        this,
        "Are you sure you want to logout?",
        "Logout Confirmation",
        JOptionPane.YES_NO_OPTION,
        JOptionPane.QUESTION_MESSAGE
    );
    
    if (confirm == JOptionPane.YES_OPTION) {
        // Close the current window
        Window window = SwingUtilities.getWindowAncestor(this);
        if (window != null) {
            window.dispose();
        }
        
        // Navigate back to login form
        showLoginForm();
    }
}

private void showLoginForm() {
    // This will depend on your application structure
    EventQueue.invokeLater(() -> {
        try {
            // Replace with your actual login form class
            // If you have a LoginFrame class:
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
            loginFrame.setLocationRelativeTo(null); // Center on screen
            
            // OR if you have a ClubConnectApp class with static method:
            // ClubConnectApp.showLogin();
            
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, 
                "Cannot open login form. Please restart the application.", 
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    });
}

    private void createContentArea() {
        contentPanel = new JPanel();
        contentLayout = new CardLayout();
        contentPanel.setLayout(contentLayout);
        contentPanel.setBackground(LIGHT_CONTENT_BG);
        contentPanel.setBorder(new EmptyBorder(25, 25, 25, 25));

        // Initialize all panels
        clubsPanel = new ClubsPanel();
        eventsPanel = new EventsPanel();
        notificationsPanel = new NotificationsPanel();
        profilePanel = new ProfilePanel();
        discussionPanel = new DiscussionPanel();

        // Add panels to card layout
        contentPanel.add(createStyledPanel(clubsPanel), "CLUBS");
        contentPanel.add(createStyledPanel(eventsPanel), "EVENTS");
        contentPanel.add(createStyledPanel(notificationsPanel), "NOTIFICATIONS");
        contentPanel.add(createStyledPanel(discussionPanel), "DISCUSSION");
        contentPanel.add(createStyledPanel(profilePanel), "PROFILE");

        // Show clubs by default
        contentLayout.show(contentPanel, "CLUBS");
    }

    private JPanel createStyledPanel(JPanel panel) {
        JPanel container = new JPanel(new BorderLayout());
        container.setBackground(LIGHT_CONTENT_BG);
        container.setBorder(new EmptyBorder(0, 0, 0, 0));
        container.add(panel, BorderLayout.CENTER);
        return container;
    }

    private void loadInitialData() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                clubsPanel.loadClubs();
                eventsPanel.loadEvents();
                notificationsPanel.loadNotifications();
                profilePanel.loadProfile();
                return null;
            }
        };
        worker.execute();
    }

    private void uploadProfilePhoto() {
    JFileChooser fileChooser = new JFileChooser();
    fileChooser.setDialogTitle("Choose Profile Photo");
    fileChooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter(
        "Image files", "jpg", "jpeg", "png", "gif", "bmp"));
    
    int result = fileChooser.showOpenDialog(this);
    if (result == JFileChooser.APPROVE_OPTION) {
        File selectedFile = fileChooser.getSelectedFile();
        
        // Create profile_photos directory if it doesn't exist
        File photosDir = new File("profile_photos");
        if (!photosDir.exists()) {
            photosDir.mkdirs();
        }
        
        // Generate unique filename
        String fileExtension = getFileExtension(selectedFile.getName());
        String newFileName = "member_" + member.getId() + "_" + System.currentTimeMillis() + "." + fileExtension;
        File destinationFile = new File(photosDir, newFileName);
        
        try {
            // Copy the file to the profile_photos directory
            java.nio.file.Files.copy(selectedFile.toPath(), destinationFile.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            
            // Update the user's profile photo path in the database
            String relativePath = "profile_photos/" + newFileName;
            boolean success = UserDAO.updateUserPhoto(member.getId(), relativePath);
            
            if (success) {
                // Update the member object
                member.setProfilePhoto(relativePath);
                
                // Refresh the profile section
                recreateSidebar();
                
                JOptionPane.showMessageDialog(this, 
                    "✅ Profile photo updated successfully!", 
                    "Success", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, 
                    " Failed to update profile photo in database.", 
                    "Error", JOptionPane.ERROR_MESSAGE);
            }
            
        } catch (java.io.IOException ex) {
            ex.printStackTrace();
            JOptionPane.showMessageDialog(this, 
                " Error copying photo file: " + ex.getMessage(), 
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}

private String getFileExtension(String fileName) {
    int lastDotIndex = fileName.lastIndexOf('.');
    if (lastDotIndex > 0 && lastDotIndex < fileName.length() - 1) {
        return fileName.substring(lastDotIndex + 1).toLowerCase();
    }
    return "jpg"; // default extension
}

    private void showProfileEditor() {
        JDialog editorDialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Edit Profile", true);
        editorDialog.setLayout(new BorderLayout());
        editorDialog.setSize(400, 500);
        editorDialog.setLocationRelativeTo(this);

        JPanel editorPanel = new JPanel();
        editorPanel.setLayout(new BoxLayout(editorPanel, BoxLayout.Y_AXIS));
        editorPanel.setBorder(new EmptyBorder(20, 20, 20, 20));

        // Form fields
        JTextField nameField = new JTextField(member.getFullname());
        JTextField emailField = new JTextField(member.getEmail());
        JPasswordField currentPassField = new JPasswordField();
        JPasswordField newPassField = new JPasswordField();
        JPasswordField confirmPassField = new JPasswordField();

        editorPanel.add(createFormField("Full Name:", nameField));
        editorPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        editorPanel.add(createFormField("Email:", emailField));
        editorPanel.add(Box.createRigidArea(new Dimension(0, 20)));

        // Password change section
        editorPanel.add(new JLabel("Change Password (leave blank to keep current):"));
        editorPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        editorPanel.add(createPasswordField("Current Password:", currentPassField));
        editorPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        editorPanel.add(createPasswordField("New Password:", newPassField));
        editorPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        editorPanel.add(createPasswordField("Confirm New Password:", confirmPassField));

        // Buttons
        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton saveBtn = new JButton("Save Changes");
        JButton cancelBtn = new JButton("Cancel");
        
        saveBtn.addActionListener(e -> {
            String newName = nameField.getText().trim();
            String newEmail = emailField.getText().trim();
            String currentPass = new String(currentPassField.getPassword());
            String newPass = new String(newPassField.getPassword());
            String confirmPass = new String(confirmPassField.getPassword());
            
            // Validation
            if (newName.isEmpty() || newEmail.isEmpty()) {
                JOptionPane.showMessageDialog(editorDialog, "Name and email cannot be empty!", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            // Check if password is being changed
            boolean changingPassword = !newPass.isEmpty() || !confirmPass.isEmpty() || !currentPass.isEmpty();
            
            if (changingPassword) {
                // Validate password fields
                if (currentPass.isEmpty()) {
                    JOptionPane.showMessageDialog(editorDialog, "Current password is required to change password!", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                
                if (newPass.isEmpty()) {
                    JOptionPane.showMessageDialog(editorDialog, "New password cannot be empty!", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                
                if (!newPass.equals(confirmPass)) {
                    JOptionPane.showMessageDialog(editorDialog, "New passwords do not match!", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                
                if (newPass.length() < 6) {
                    JOptionPane.showMessageDialog(editorDialog, "New password must be at least 6 characters long!", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            }
            
            // Update profile in database
            boolean success;
            if (changingPassword) {
                success = updateProfileWithPassword(member.getId(), newName, newEmail, currentPass, newPass);
            } else {
                success = updateProfileWithoutPassword(member.getId(), newName, newEmail);
            }
            
            if (success) {
                // Update current member object
                member.setFullname(newName);
                member.setEmail(newEmail);
                
                JOptionPane.showMessageDialog(editorDialog, "Profile updated successfully!\nYou can now login with your new credentials.", "Success", JOptionPane.INFORMATION_MESSAGE);
                editorDialog.dispose();
                
                // Refresh the UI to show updated name
                recreateSidebar();
            } else {
                JOptionPane.showMessageDialog(editorDialog, "Failed to update profile. Please check your current password.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });
        
        cancelBtn.addActionListener(e -> editorDialog.dispose());
        
        buttonPanel.add(saveBtn);
        buttonPanel.add(cancelBtn);
        
        editorPanel.add(Box.createVerticalGlue());
        editorPanel.add(buttonPanel);

        editorDialog.add(editorPanel);
        editorDialog.setVisible(true);
    }

    // Helper methods for form fields
    private JPanel createFormField(String label, JTextField field) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel(label), BorderLayout.NORTH);
        field.setBorder(new LineBorder(new Color(200, 200, 200)));
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createPasswordField(String label, JPasswordField field) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(new JLabel(label), BorderLayout.NORTH);
        field.setBorder(new LineBorder(new Color(200, 200, 200)));
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    // Database update methods
    private boolean updateProfileWithoutPassword(int userId, String newName, String newEmail) {
        return UserDAO.updateProfile(userId, newName, newEmail);
    }

    private boolean updateProfileWithPassword(int userId, String newName, String newEmail, String currentPass, String newPass) {
        // First verify current password
        if (!verifyCurrentPassword(userId, currentPass)) {
            return false;
        }
        
        // Then update profile with new password
        return UserDAO.updateUserProfile(userId, newName, newEmail, newPass);
    }

    private boolean verifyCurrentPassword(int userId, String currentPassword) {
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT password_hash FROM users WHERE id = ?")) {
            
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            
            if (rs.next()) {
                String storedHash = rs.getString("password_hash");
                // Use BCrypt to verify the current password
                return BCrypt.checkpw(currentPassword, storedHash);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return false;
    }

    private void toggleTheme() {
        darkMode = !darkMode;
        applyTheme();
    }

    private void applyTheme() {
        Color sidebarBg = darkMode ? DARK_SIDEBAR_BG : LIGHT_SIDEBAR_BG;
        Color contentBg = darkMode ? DARK_CONTENT_BG : LIGHT_CONTENT_BG;
        Color textColor = darkMode ? Color.WHITE : Color.BLACK;

        sidebarPanel.setBackground(sidebarBg);
        contentPanel.setBackground(contentBg);
        
        // Update all child components
        updateComponentColors(sidebarPanel, textColor, sidebarBg);
        updateComponentColors(contentPanel, textColor, contentBg);
        
        recreateSidebar();
    }

    private void updateComponentColors(Container container, Color foreground, Color background) {
        for (Component comp : container.getComponents()) {
            if (comp instanceof JComponent) {
                ((JComponent) comp).setForeground(foreground);
                ((JComponent) comp).setBackground(background);
            }
            if (comp instanceof Container) {
                updateComponentColors((Container) comp, foreground, background);
            }
        }
    }

    private void recreateSidebar() {
        remove(sidebarPanel);
        createSidebar();
        revalidate();
        repaint();
    }

    // Navigation button listener
    private class NavButtonListener implements ActionListener {
        private final String buttonText;
        
        public NavButtonListener(String text) {
            this.buttonText = text;
        }
        
        @Override
        public void actionPerformed(ActionEvent e) {
            switch (buttonText) {
                case "🏠 Clubs & Membership":
                    contentLayout.show(contentPanel, "CLUBS");
                    clubsPanel.loadClubs();
                    break;
                case "📅 Events & RSVP":
                    contentLayout.show(contentPanel, "EVENTS");
                    eventsPanel.loadEvents();
                    break;
                case "🔔 Notifications":
                    contentLayout.show(contentPanel, "NOTIFICATIONS");
                    notificationsPanel.loadNotifications();
                    break;
                case "💬 Discussion Board":
                    contentLayout.show(contentPanel, "DISCUSSION");
                    discussionPanel.refreshMessages();
                    break;
                case "📊 Event History":
                    contentLayout.show(contentPanel, "PROFILE");
                    profilePanel.loadProfile();
                    break;
            }
        }
    }

    // ==================== INNER PANEL CLASSES ====================

    private class ClubsPanel extends JPanel {
        private DefaultTableModel clubsModel;
        private JTable clubsTable;
        private JTextField searchField;
        private JComboBox<String> categoryFilter;

        public ClubsPanel() {
            initializeUI();
        }

        private void initializeUI() {
            setLayout(new BorderLayout(10, 10));
            setBackground(LIGHT_CONTENT_BG);

            // Header
            JLabel header = new JLabel("Clubs & Membership");
            header.setFont(new Font("SansSerif", Font.BOLD, 24));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            add(header, BorderLayout.NORTH);

            // Search and filter panel
            JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            controlPanel.setBackground(LIGHT_CONTENT_BG);
            
            searchField = new JTextField(20);
            searchField.putClientProperty("JTextField.placeholderText", "Search clubs...");
            
            JButton searchBtn = new JButton("Search");
            searchBtn.addActionListener(e -> loadClubs());
            
            categoryFilter = new JComboBox<>();
            categoryFilter.addItem("All Categories");
            List<String> categories = ClubDAO.getCategories();
            if (categories != null) categories.forEach(categoryFilter::addItem);
            
            JButton applyBtn = new JButton("Apply to Selected Club");
            applyBtn.addActionListener(e -> applyToSelectedClub());
            
            controlPanel.add(new JLabel("Search:"));
            controlPanel.add(searchField);
            controlPanel.add(searchBtn);
            controlPanel.add(new JLabel("Category:"));
            controlPanel.add(categoryFilter);
            controlPanel.add(applyBtn);
            
            add(controlPanel, BorderLayout.NORTH);

            // Clubs table
            clubsModel = new DefaultTableModel(
                new Object[]{"ID", "Name", "Category", "Leader", "Status", "Members", "My Status"}, 0
            ) {
                public boolean isCellEditable(int row, int col) { return false; }
            };
            
            clubsTable = new JTable(clubsModel);
            clubsTable.setRowHeight(30);
            clubsTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
            clubsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            
            JScrollPane scrollPane = new JScrollPane(clubsTable);
            scrollPane.setBorder(new LineBorder(new Color(229, 231, 235)));
            add(scrollPane, BorderLayout.CENTER);
        }

        public void loadClubs() {
            SwingWorker<List<Club>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<Club> doInBackground() {
                    String query = searchField.getText().trim();
                    String cat = categoryFilter.getSelectedItem().toString();
                    return ClubDAO.searchClubs(query, "All Categories".equals(cat) ? null : cat);
                }

                @Override
                protected void done() {
                    try {
                        List<Club> clubs = get();
                        clubsModel.setRowCount(0);
                        for (Club club : clubs) {
                            String myStatus = MembershipDAO.getMembershipStatus(club.getId(), member.getId());
                            clubsModel.addRow(new Object[]{
                                club.getId(),
                                club.getName(),
                                club.getCategory(),
                                club.getLeaderName() == null ? "None" : club.getLeaderName(),
                                club.getStatus(),
                                club.getMemberCount(),
                                myStatus
                            });
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(ClubsPanel.this, 
                            "Failed to load clubs: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        }

        private void applyToSelectedClub() {
            int row = clubsTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Please select a club first.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            
            int clubId = (int) clubsModel.getValueAt(row, 0);
            String clubName = (String) clubsModel.getValueAt(row, 1);
            
            if (MembershipDAO.isMemberOrPending(clubId, member.getId())) {
                JOptionPane.showMessageDialog(this, 
                    "You already belong to or have a pending application for " + clubName, 
                    "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            
            String message = JOptionPane.showInputDialog(this, 
                "Why do you want to join " + clubName + "?", "Application Message", JOptionPane.QUESTION_MESSAGE);
            
            boolean success = MembershipDAO.applyToClub(clubId, member.getId(), message == null ? "" : message);
            if (success) {
                JOptionPane.showMessageDialog(this, "Application submitted successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                loadClubs();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to submit application.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private class EventsPanel extends JPanel {
        private DefaultTableModel eventsModel;
        private JTable eventsTable;
        private JComboBox<String> clubFilter;

        public EventsPanel() {
            initializeUI();
        }

        private void initializeUI() {
            setLayout(new BorderLayout(10, 10));
            setBackground(LIGHT_CONTENT_BG);

            JLabel header = new JLabel("Events & RSVP");
            header.setFont(new Font("SansSerif", Font.BOLD, 24));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            add(header, BorderLayout.NORTH);

            // Controls
            JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            controlPanel.setBackground(LIGHT_CONTENT_BG);
            
            clubFilter = new JComboBox<>();
            clubFilter.addItem("All Clubs");
            List<Club> clubs = ClubDAO.getClubs(null);
            if (clubs != null) clubs.forEach(c -> clubFilter.addItem(c.getId() + " - " + c.getName()));
            
            JButton loadBtn = new JButton("Load Events");
            loadBtn.addActionListener(e -> loadEvents());
            
            JButton rsvpBtn = new JButton("RSVP to Selected");
            rsvpBtn.addActionListener(e -> rsvpToEvent());
            
            JButton cancelBtn = new JButton("Cancel RSVP");
            cancelBtn.addActionListener(e -> cancelRsvp());
            
            controlPanel.add(new JLabel("Filter by Club:"));
            controlPanel.add(clubFilter);
            controlPanel.add(loadBtn);
            controlPanel.add(rsvpBtn);
            controlPanel.add(cancelBtn);
            
            add(controlPanel, BorderLayout.NORTH);

            // Events table
            eventsModel = new DefaultTableModel(
                new Object[]{"ID", "Title", "Club", "Date & Time", "Venue", "Capacity", "My RSVP", "Status"}, 0
            ) {
                public boolean isCellEditable(int r, int c) { return false; }
            };
            
            eventsTable = new JTable(eventsModel);
            eventsTable.setRowHeight(30);
            add(new JScrollPane(eventsTable), BorderLayout.CENTER);
        }

        public void loadEvents() {
            SwingWorker<List<Event>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<Event> doInBackground() {
                    String selected = clubFilter.getSelectedItem().toString();
                    Integer clubId = "All Clubs".equals(selected) ? null : 
                        Integer.parseInt(selected.split(" - ")[0]);
                    return EventDAO.getUpcomingEvents(clubId);
                }

                @Override
                protected void done() {
                    try {
                        List<Event> events = get();
                        eventsModel.setRowCount(0);
                        for (Event event : events) {
                            boolean isRsvped = EventDAO.isUserRsvped(event.getId(), member.getId());
                            eventsModel.addRow(new Object[]{
                                event.getId(),
                                event.getTitle(),
                                event.getClubName(),
                                event.getEventDate() != null ? event.getEventDate().format(DT_FMT) : "",
                                event.getVenue(),
                                event.getCapacity(),
                                isRsvped ? "✅ Yes" : "❌ No",
                                event.getBudgetStatus()
                            });
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(EventsPanel.this, 
                            "Failed to load events: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        }

        private void rsvpToEvent() {
            int row = eventsTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Please select an event first.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            
            int eventId = (int) eventsModel.getValueAt(row, 0);
            int capacity = (int) eventsModel.getValueAt(row, 5);
            int rsvpCount = EventDAO.getRsvpCount(eventId);
            
            if (rsvpCount >= capacity) {
                JOptionPane.showMessageDialog(this, "This event is already full.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            
            boolean success = EventDAO.addRsvp(eventId, member.getId());
            if (success) {
                JOptionPane.showMessageDialog(this, "RSVP confirmed!", "Success", JOptionPane.INFORMATION_MESSAGE);
                loadEvents();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to RSVP.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }

        private void cancelRsvp() {
            int row = eventsTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Please select an event first.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            
            int eventId = (int) eventsModel.getValueAt(row, 0);
            boolean success = EventDAO.removeRsvp(eventId, member.getId());
            if (success) {
                JOptionPane.showMessageDialog(this, "RSVP cancelled.", "Success", JOptionPane.INFORMATION_MESSAGE);
                loadEvents();
            } else {
                JOptionPane.showMessageDialog(this, "Failed to cancel RSVP.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private class NotificationsPanel extends JPanel {
        private JTextArea notificationsArea;
        
        public NotificationsPanel() {
            initializeUI();
        }
        
        private void initializeUI() {
            setLayout(new BorderLayout(10, 10));
            setBackground(LIGHT_CONTENT_BG);
            
            JLabel header = new JLabel("Notifications");
            header.setFont(new Font("SansSerif", Font.BOLD, 24));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            add(header, BorderLayout.NORTH);
            
            JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            JButton refreshBtn = new JButton("Refresh");
            refreshBtn.addActionListener(e -> loadNotifications());
            controlPanel.add(refreshBtn);
            add(controlPanel, BorderLayout.NORTH);
            
            notificationsArea = new JTextArea(20, 60);
            notificationsArea.setEditable(false);
            notificationsArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
            add(new JScrollPane(notificationsArea), BorderLayout.CENTER);
        }
        
        public void loadNotifications() {
            SwingWorker<List<Notification>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<Notification> doInBackground() {
                    List<Integer> clubIds = MembershipDAO.getJoinedClubIds(member.getId());
                    List<Notification> notifications = clubIds.stream()
                        .flatMap(cid -> NotificationDAO.getNotificationsByClub(cid).stream())
                        .collect(Collectors.toList());
                    notifications.addAll(NotificationDAO.getAllNotifications().stream()
                        .filter(n -> n.getClubId() == null)
                        .collect(Collectors.toList()));
                    notifications.sort((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()));
                    return notifications;
                }
                
                @Override
                protected void done() {
                    try {
                        List<Notification> notifications = get();
                        notificationsArea.setText("");
                        for (Notification n : notifications) {
                            String time = n.getCreatedAt() != null ? n.getCreatedAt().toString() : "";
                            notificationsArea.append("[" + time + "]\n" + n.getMessage() + "\n\n");
                        }
                        if (notifications.isEmpty()) {
                            notificationsArea.setText("No notifications available.");
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        notificationsArea.setText("Failed to load notifications: " + ex.getMessage());
                    }
                }
            };
            worker.execute();
        }
    }

    private class ProfilePanel extends JPanel {
        private DefaultTableModel historyModel;
        private JTable historyTable;
        private JComboBox<Club> clubFilter;
        
        public ProfilePanel() {
            initializeUI();
        }
        
        private void initializeUI() {
            setLayout(new BorderLayout(10, 10));
            setBackground(LIGHT_CONTENT_BG);
            
            JLabel header = new JLabel("My Profile & Event History");
            header.setFont(new Font("SansSerif", Font.BOLD, 24));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            add(header, BorderLayout.NORTH);
            
            // Event history table
            JPanel historyPanel = new JPanel(new BorderLayout());
            historyPanel.setBorder(BorderFactory.createTitledBorder("Event History"));
            
            JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            filterPanel.add(new JLabel("Filter by Club:"));
            clubFilter = new JComboBox<>();
            clubFilter.addItem(new Club(0, "All Clubs", "", ""));
            List<Club> joinedClubs = MembershipDAO.getJoinedClubs(member.getId());
            if (joinedClubs != null) joinedClubs.forEach(clubFilter::addItem);
            clubFilter.addActionListener(e -> loadProfile());
            filterPanel.add(clubFilter);
            
            JButton exportBtn = new JButton("Export to CSV");
            exportBtn.addActionListener(e -> exportHistoryCsv());
            filterPanel.add(exportBtn);
            
            historyPanel.add(filterPanel, BorderLayout.NORTH);
            
            historyModel = new DefaultTableModel(
                new Object[]{"Event ID", "Title", "Club", "Date", "RSVP", "Attended"}, 0
            ) {
                public boolean isCellEditable(int r, int c) { return false; }
            };
            
            historyTable = new JTable(historyModel);
            historyPanel.add(new JScrollPane(historyTable), BorderLayout.CENTER);
            
            add(historyPanel, BorderLayout.CENTER);
        }
        
        public void loadProfile() {
            SwingWorker<List<Event>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<Event> doInBackground() {
                    Club selected = (Club) clubFilter.getSelectedItem();
                    Integer clubId = (selected != null && selected.getId() != 0) ? selected.getId() : null;
                    
                    if (clubId != null) {
                        return EventDAO.getEventsByClub(clubId);
                    } else {
                        return EventDAO.getEventsForMember(member.getId());
                    }
                }
                
                @Override
                protected void done() {
                    try {
                        List<Event> events = get();
                        historyModel.setRowCount(0);
                        for (Event event : events) {
                            boolean rsvped = EventDAO.isUserRsvped(event.getId(), member.getId());
                            boolean attended = EventDAO.didUserAttend(event.getId(), member.getId());
                            historyModel.addRow(new Object[]{
                                event.getId(),
                                event.getTitle(),
                                event.getClubName(),
                                event.getEventDate() != null ? event.getEventDate().format(DT_FMT) : "",
                                rsvped ? "Yes" : "No",
                                attended ? "Yes" : "No"
                            });
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(ProfilePanel.this,
                            "Failed to load event history: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        }
        
        public void exportHistoryCsv() {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Export Event History as CSV");
            
            if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try (FileWriter writer = new FileWriter(fileChooser.getSelectedFile() + ".csv")) {
                    // Write headers
                    for (int i = 0; i < historyModel.getColumnCount(); i++) {
                        writer.write(historyModel.getColumnName(i));
                        if (i < historyModel.getColumnCount() - 1) writer.write(",");
                    }
                    writer.write("\n");
                    
                    // Write data
                    for (int row = 0; row < historyModel.getRowCount(); row++) {
                        for (int col = 0; col < historyModel.getColumnCount(); col++) {
                            writer.write(String.valueOf(historyModel.getValueAt(row, col)));
                            if (col < historyModel.getColumnCount() - 1) writer.write(",");
                        }
                        writer.write("\n");
                    }
                    
                    JOptionPane.showMessageDialog(this, 
                        "Event history exported successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(this,
                        "Failed to export CSV: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }
    }

  private class DiscussionPanel extends JPanel {
    private JComboBox<Club> clubComboBox;
    private JTextField messageField;
    private JButton sendButton;
    private DefaultListModel<String> messageModel;
    private JList<String> messageList;
    private Timer refreshTimer;
    private int currentClubId = -1;

    public DiscussionPanel() {
        initializeUI();
        startAutoRefresh();
    }

    private void initializeUI() {
        setLayout(new BorderLayout(10, 10));
        setBackground(LIGHT_CONTENT_BG);

        // Header
        JLabel header = new JLabel("💬 Club Discussion Board");
        header.setFont(new Font("SansSerif", Font.BOLD, 24));
        header.setBorder(new EmptyBorder(0, 0, 20, 0));
        add(header, BorderLayout.NORTH);

        // Club selection panel
        JPanel clubSelectionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        clubSelectionPanel.setBackground(LIGHT_CONTENT_BG);
        clubSelectionPanel.add(new JLabel("Select Club:"));
        
        clubComboBox = new JComboBox<>();
        clubComboBox.setPreferredSize(new Dimension(250, 30));
        clubComboBox.addActionListener(e -> onClubSelected());
        clubSelectionPanel.add(clubComboBox);
        
        JButton refreshBtn = new JButton("🔄 Refresh");
        refreshBtn.addActionListener(e -> refreshMessages());
        clubSelectionPanel.add(refreshBtn);
        
        add(clubSelectionPanel, BorderLayout.NORTH);

        // Main chat area
        createChatArea();
        
        // Message input panel
        createInputPanel();

        loadJoinedClubs();
    }

    private void createChatArea() {
        JPanel chatContainer = new JPanel(new BorderLayout());
        chatContainer.setBorder(BorderFactory.createTitledBorder("Live Chat"));
        
        // Use JList for better message display
        messageModel = new DefaultListModel<>();
        messageList = new JList<>(messageModel);
        messageList.setCellRenderer(new MessageRenderer());
        messageList.setBackground(new Color(240, 242, 245));
        messageList.setSelectionBackground(new Color(240, 242, 245));
        
        JScrollPane scrollPane = new JScrollPane(messageList);
        scrollPane.setPreferredSize(new Dimension(600, 400));
        scrollPane.getVerticalScrollBar().addAdjustmentListener(e -> {
            if (!e.getValueIsAdjusting()) {
                e.getAdjustable().setValue(e.getAdjustable().getMaximum());
            }
        });
        
        chatContainer.add(scrollPane, BorderLayout.CENTER);
        add(chatContainer, BorderLayout.CENTER);
    }

    private void createInputPanel() {
        JPanel inputPanel = new JPanel(new BorderLayout(10, 10));
        inputPanel.setBorder(new EmptyBorder(10, 10, 10, 10));
        inputPanel.setBackground(LIGHT_CONTENT_BG);

        messageField = new JTextField();
        messageField.setPreferredSize(new Dimension(400, 35));
        messageField.putClientProperty("JTextField.placeholderText", "Type your message here...");
        messageField.addActionListener(e -> sendMessage());
        
        sendButton = new JButton("📤 Send");
        sendButton.setPreferredSize(new Dimension(80, 35));
        sendButton.setBackground(new Color(0, 132, 255));
        sendButton.setForeground(Color.WHITE);
        sendButton.setFocusPainted(false);
        sendButton.addActionListener(e -> sendMessage());

        inputPanel.add(messageField, BorderLayout.CENTER);
        inputPanel.add(sendButton, BorderLayout.EAST);
        add(inputPanel, BorderLayout.SOUTH);
    }

    private void loadJoinedClubs() {
        SwingWorker<List<Club>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Club> doInBackground() {
                return MembershipDAO.getJoinedClubs(member.getId());
            }

            @Override
            protected void done() {
                try {
                    List<Club> clubs = get();
                    clubComboBox.removeAllItems();
                    if (clubs != null && !clubs.isEmpty()) {
                        clubs.forEach(clubComboBox::addItem);
                        if (clubComboBox.getItemCount() > 0) {
                            clubComboBox.setSelectedIndex(0);
                        }
                    } else {
                        messageModel.addElement("⚠️ You are not a member of any clubs yet.");
                        messageField.setEnabled(false);
                        sendButton.setEnabled(false);
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    messageModel.addElement("❌ Error loading clubs: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private void onClubSelected() {
        Club selectedClub = (Club) clubComboBox.getSelectedItem();
        if (selectedClub != null) {
            currentClubId = selectedClub.getId();
            refreshMessages();
            messageField.setEnabled(true);
            sendButton.setEnabled(true);
        }
    }

    public void refreshMessages() {
        if (currentClubId == -1) return;

        SwingWorker<List<Discussion>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<Discussion> doInBackground() {
                return DiscussionDAO.getDiscussionsByClub(currentClubId);
            }

            @Override
            protected void done() {
                try {
                    List<Discussion> messages = get();
                    messageModel.clear();
                    
                    if (messages == null || messages.isEmpty()) {
                        messageModel.addElement("💬 No messages yet. Start the conversation!");
                        return;
                    }

                    for (Discussion msg : messages) {
                        String senderName = msg.getUserName() != null ? msg.getUserName() : "Unknown";
                        String timestamp = msg.getCreatedAt() != null ? 
                            formatTime(msg.getCreatedAt()) : "";
                        
                        String displayText;
                        if (msg.getUserId() == member.getId()) {
                            // Current user's message (right aligned)
                            displayText = String.format("🟢 You (%s): %s", timestamp, msg.getMessage());
                        } else {
                            // Other user's message - need to get user role
                            String userRole = getUserRole(msg.getUserId());
                            String roleIndicator = "MEMBER".equals(userRole) ? "👤" : "👑";
                            displayText = String.format("%s %s (%s): %s", 
                                roleIndicator, senderName, timestamp, msg.getMessage());
                        }
                        messageModel.addElement(displayText);
                    }
                    
                    // Auto-scroll to bottom
                    if (messageModel.size() > 0) {
                        messageList.ensureIndexIsVisible(messageModel.size() - 1);
                    }
                    
                } catch (Exception ex) {
                    ex.printStackTrace();
                    messageModel.addElement("❌ Error loading messages: " + ex.getMessage());
                }
            }
        };
        worker.execute();
    }

    private String formatTime(Timestamp timestamp) {
        // Format timestamp to HH:mm
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("HH:mm");
        return sdf.format(timestamp);
    }

    private String getUserRole(int userId) {
        // Get user role from database
        String sql = "SELECT role FROM users WHERE id = ?";
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getString("role");
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return "MEMBER"; // default
    }

    private void sendMessage() {
        String messageText = messageField.getText().trim();
        if (messageText.isEmpty() || currentClubId == -1) {
            return;
        }

        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() {
                return DiscussionDAO.addMessage(currentClubId, member.getId(), messageText);
            }

            @Override
            protected void done() {
                try {
                    boolean success = get();
                    if (success) {
                        messageField.setText("");
                        refreshMessages();
                    } else {
                        JOptionPane.showMessageDialog(DiscussionPanel.this,
                            "Failed to send message. Please try again.",
                            "Error", JOptionPane.ERROR_MESSAGE);
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(DiscussionPanel.this,
                        "Error sending message: " + ex.getMessage(),
                        "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void startAutoRefresh() {
        refreshTimer = new Timer(3000, e -> {
            if (currentClubId != -1) {
                refreshMessages();
            }
        });
        refreshTimer.start();
    }

    // Custom renderer for message bubbles
    private class MessageRenderer extends JLabel implements ListCellRenderer<String> {
        public MessageRenderer() {
            setOpaque(true);
            setBorder(new EmptyBorder(5, 10, 5, 10));
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends String> list, String value, 
                                                     int index, boolean isSelected, boolean cellHasFocus) {
            setText("<html><div style='width: 500px;'>" + value + "</div></html>");
            
            // Style based on message type
            if (value.startsWith("🟢 You")) {
                // Current user's message - right aligned, green background
                setBackground(new Color(220, 248, 198)); // WhatsApp green
                setForeground(Color.BLACK);
                setHorizontalAlignment(SwingConstants.RIGHT);
            } else if (value.startsWith("👑")) {
                // Leader's message - left aligned, gold background
                setBackground(new Color(255, 250, 205)); // Light yellow
                setForeground(Color.BLACK);
                setHorizontalAlignment(SwingConstants.LEFT);
            } else {
                // Other member's message - left aligned, light gray
                setBackground(Color.WHITE);
                setForeground(Color.BLACK);
                setHorizontalAlignment(SwingConstants.LEFT);
            }
            
            return this;
        }
    }

    @Override
    public void removeNotify() {
        super.removeNotify();
        if (refreshTimer != null) {
            refreshTimer.stop();
        }
    }
}
}