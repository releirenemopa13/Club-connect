package clubconnect.ui;

import clubconnect.dao.ClubDAO;
import clubconnect.dao.NotificationDAO;
import clubconnect.dao.UserDAO;
import clubconnect.dao.BudgetDAO;
import clubconnect.dao.EventDAO;
import clubconnect.db.DBManager;
import clubconnect.session.UserSession;
import clubconnect.model.Club;
import clubconnect.model.User;
import clubconnect.model.Budget;
import clubconnect.model.Event;
import clubconnect.model.Notification;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.List;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;
import org.mindrot.jbcrypt.BCrypt;

public class AdminDashboard extends JPanel {
    private final User currentAdmin;
    
    // UI Components
    private JPanel sidebarPanel;
    private JPanel contentPanel;
    private CardLayout contentLayout;
    
    // Current panels
    private UsersPanel usersPanel;
    private EventsPanel eventsPanel;
    private ReportsPanel reportsPanel;
    private NotificationsPanel notificationsPanel;
    private ManageClubsPanel manageClubsPanel;
    private BudgetsPanel budgetsPanel;
    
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
    
    public AdminDashboard(User admin) {
        this.currentAdmin = admin;
        UserSession.set(admin);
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
        JLabel welcomeLabel = new JLabel("Welcome, Admin " + currentAdmin.getFullname() + "! 👑");
        welcomeLabel.setForeground(Color.WHITE);
        welcomeLabel.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 18));
        headerPanel.add(welcomeLabel, BorderLayout.WEST);

        // Theme toggle on the right
        JPanel themePanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        themePanel.setOpaque(false);
        
        JLabel themeLabel = new JLabel(darkMode ? "☀️ Light Mode" : "🌙 Dark Mode");
        themeLabel.setForeground(Color.WHITE);
        themeLabel.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 14));
        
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
            "👥 User Management",
            "📅 Event Approvals", 
            "💰 Budget Management",
            "🏢 Club Management",
            "📈 Analytics & Reports",
            "🔔 System Notifications"
        };

        for (String item : navItems) {
            JButton navButton = createNavButton(item);
            navButton.addActionListener(new AdminNavButtonListener(item));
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
            if (currentAdmin.getProfilePhoto() != null && !currentAdmin.getProfilePhoto().isEmpty()) {
                File photoFile = new File(currentAdmin.getProfilePhoto());
                if (photoFile.exists()) {
                    try {
                        // Load and draw the actual photo
                        ImageIcon photoIcon = new ImageIcon(currentAdmin.getProfilePhoto());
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
            g2.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 24));
            String initial = currentAdmin.getFullname() != null && !currentAdmin.getFullname().isEmpty() 
                ? currentAdmin.getFullname().substring(0, 1).toUpperCase() 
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
    JLabel nameLabel = new JLabel(currentAdmin.getFullname());
    nameLabel.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 16));
    nameLabel.setForeground(new Color(31, 41, 55));
    nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);  // Centered

    JLabel emailLabel = new JLabel(currentAdmin.getEmail());
    emailLabel.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 12));
    emailLabel.setForeground(new Color(107, 114, 128));
    emailLabel.setAlignmentX(Component.CENTER_ALIGNMENT);  // Centered

    JLabel roleLabel = new JLabel("System Administrator");
    roleLabel.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 11));
    roleLabel.setForeground(ACCENT_COLOR);
    roleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);  // Centered

    // Edit profile button
    JButton editProfileBtn = new JButton("✏️ Edit Profile");
    editProfileBtn.setAlignmentX(Component.CENTER_ALIGNMENT);  // Centered
    editProfileBtn.setMaximumSize(new Dimension(120, 30));
    editProfileBtn.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 12));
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
        button.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 14));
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
        button.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 14));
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

        button.addActionListener(e -> doLogout());

        return button;
    }

    private void createContentArea() {
        contentPanel = new JPanel();
        contentLayout = new CardLayout();
        contentPanel.setLayout(contentLayout);
        contentPanel.setBackground(LIGHT_CONTENT_BG);
        contentPanel.setBorder(new EmptyBorder(25, 25, 25, 25));

        // Initialize all panels
        usersPanel = new UsersPanel();
        eventsPanel = new EventsPanel();
        budgetsPanel = new BudgetsPanel();
        manageClubsPanel = new ManageClubsPanel();
        reportsPanel = new ReportsPanel();
        notificationsPanel = new NotificationsPanel();

        // Add panels to card layout
        contentPanel.add(createStyledPanel(usersPanel), "USERS");
        contentPanel.add(createStyledPanel(eventsPanel), "EVENTS");
        contentPanel.add(createStyledPanel(budgetsPanel), "BUDGETS");
        contentPanel.add(createStyledPanel(manageClubsPanel), "CLUBS");
        contentPanel.add(createStyledPanel(reportsPanel), "REPORTS");
        contentPanel.add(createStyledPanel(notificationsPanel), "NOTIFICATIONS");

        // Show users by default
        contentLayout.show(contentPanel, "USERS");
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
                usersPanel.loadUsers();
                eventsPanel.loadEvents();
                budgetsPanel.loadBudgets();
                reportsPanel.loadReports(); // Load reports initially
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
        String newFileName = "admin_" + currentAdmin.getId() + "_" + System.currentTimeMillis() + "." + fileExtension;
        File destinationFile = new File(photosDir, newFileName);
        
        try {
            // Copy the file to the profile_photos directory
            java.nio.file.Files.copy(selectedFile.toPath(), destinationFile.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            
            // Update the user's profile photo path in the database
            String relativePath = "profile_photos/" + newFileName;
            boolean success = UserDAO.updateUserPhoto(currentAdmin.getId(), relativePath);
            
            if (success) {
                // Update the current admin object
                currentAdmin.setProfilePhoto(relativePath);
                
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
            
        } catch (IOException ex) {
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
        JTextField nameField = new JTextField(currentAdmin.getFullname());
        JTextField emailField = new JTextField(currentAdmin.getEmail());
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
                success = updateProfileWithPassword(currentAdmin.getId(), newName, newEmail, currentPass, newPass);
            } else {
                success = updateProfileWithoutPassword(currentAdmin.getId(), newName, newEmail);
            }
            
            if (success) {
                // Update current admin object
                currentAdmin.setFullname(newName);
                currentAdmin.setEmail(newEmail);
                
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

   private void doLogout() {
    int confirm = JOptionPane.showConfirmDialog(
        this,
        "Are you sure you want to logout?",
        "Logout Confirmation",
        JOptionPane.YES_NO_OPTION
    );
    if (confirm == JOptionPane.YES_OPTION) {
        // Clear the user session first
        UserSession.clear();
        
        // Get the main window
        Window window = SwingUtilities.getWindowAncestor(this);
        if (window != null) {
            // If this is a JFrame, dispose it
            if (window instanceof JFrame) {
                ((JFrame) window).dispose();
            } else {
                window.dispose();
            }
        }
        
        // Navigate back to login form
        showLoginForm();
    }
}

private void showLoginForm() {
    // Assuming you have a LoginFrame or similar class
    // This will vary based on your application structure
    
    // Option 1: If you have a static method to show login
    // LoginFrame.showLogin();
    
    // Option 2: Create new login instance
    EventQueue.invokeLater(() -> {
        try {
            // Replace with your actual login form class
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
        } catch (Exception e) {
            e.printStackTrace();
        }
    });
}

    // ==================== INNER PANEL CLASSES ====================

    private class UsersPanel extends JPanel {
        private DefaultTableModel usersModel;
        private JTable usersTable;
        private JTextField searchField;

        public UsersPanel() {
            initializeUI();
        }

        private void initializeUI() {
            setLayout(new BorderLayout(10, 10));
            setBackground(LIGHT_CONTENT_BG);
            setBorder(new EmptyBorder(10, 10, 10, 10));

            JLabel header = new JLabel("User Management");
            header.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 24));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            add(header, BorderLayout.NORTH);

            // Search panel
            JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
            searchPanel.setBackground(LIGHT_CONTENT_BG);
            
            searchField = new JTextField(20);
            searchField.putClientProperty("JTextField.placeholderText", "Search users by name or email...");
            
            JButton searchBtn = createActionButton("🔍 Search", ACCENT_COLOR);
            JButton refreshBtn = createActionButton("🔄 Refresh", new Color(100, 100, 100));
            
            searchBtn.addActionListener(e -> loadUsers());
            refreshBtn.addActionListener(e -> {
                searchField.setText("");
                loadUsers();
            });
            
            searchPanel.add(new JLabel("Search:"));
            searchPanel.add(searchField);
            searchPanel.add(searchBtn);
            searchPanel.add(refreshBtn);
            add(searchPanel, BorderLayout.NORTH);

            // Users table
            usersModel = new DefaultTableModel(
                new Object[]{"ID", "Name", "Email", "Role"}, 0
            ) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            
            usersTable = new JTable(usersModel);
            usersTable.setRowHeight(35);
            usersTable.getTableHeader().setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
            usersTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            
            JScrollPane scrollPane = new JScrollPane(usersTable);
            scrollPane.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(200, 200, 200), 1, true),
                new EmptyBorder(5, 5, 5, 5)
            ));
            add(scrollPane, BorderLayout.CENTER);

            // Action buttons
            JPanel actionPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
            JButton promoteBtn = createActionButton("👑 Promote to Leader", new Color(255, 193, 7));
            JButton deleteBtn = createActionButton("🗑️ Delete User", new Color(220, 38, 38));
            JButton detailsBtn = createActionButton("📋 View Details", new Color(101, 163, 13));
            
            promoteBtn.addActionListener(e -> promoteToLeader());
            deleteBtn.addActionListener(e -> deleteUser());
            detailsBtn.addActionListener(e -> showUserDetails());
            
            actionPanel.add(promoteBtn);
            actionPanel.add(deleteBtn);
            actionPanel.add(detailsBtn);
            add(actionPanel, BorderLayout.SOUTH);
        }

        private JButton createActionButton(String text, Color color) {
            JButton button = new JButton(text);
            button.setBackground(color);
            button.setForeground(Color.WHITE);
            button.setFocusPainted(false);
            button.setBorder(new EmptyBorder(8, 12, 8, 12));
            button.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
            return button;
        }

        public void loadUsers() {
            SwingWorker<List<User>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<User> doInBackground() {
                    String query = searchField.getText().trim();
                    return UserDAO.searchUsers(query);
                }

                @Override
                protected void done() {
                    try {
                        List<User> users = get();
                        usersModel.setRowCount(0);
                        for (User user : users) {
                            usersModel.addRow(new Object[]{
                                user.getId(),
                                user.getFullname(),
                                user.getEmail(),
                                user.getRole()
                            });
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(UsersPanel.this, 
                            "Failed to load users: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        }

        private void promoteToLeader() {
            int row = usersTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Please select a user to promote.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            int userId = (int) usersModel.getValueAt(row, 0);
            String userName = (String) usersModel.getValueAt(row, 1);

            // Load clubs for assignment
            List<Club> clubs = ClubDAO.getClubs(null);
            if (clubs.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No clubs available. Create a club first.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            JComboBox<String> clubDropdown = new JComboBox<>();
            for (Club club : clubs) {
                clubDropdown.addItem(club.getId() + " - " + club.getName());
            }

            JPanel panel = new JPanel(new GridLayout(2, 1, 5, 5));
            panel.add(new JLabel("Select club to assign " + userName + " as Leader:"));
            panel.add(clubDropdown);

            int choice = JOptionPane.showConfirmDialog(this, panel, "Assign Leader", JOptionPane.OK_CANCEL_OPTION);
            if (choice != JOptionPane.OK_OPTION) return;

            String selected = (String) clubDropdown.getSelectedItem();
            if (selected == null) return;
            int clubId = Integer.parseInt(selected.split(" - ")[0]);

            try (Connection conn = DBManager.getConnection()) {
                conn.setAutoCommit(false);

                // Check if user already leads a club
                try (PreparedStatement check = conn.prepareStatement(
                        "SELECT COUNT(*) FROM clubs WHERE leader_user_id=?")) {
                    check.setInt(1, userId);
                    ResultSet rs = check.executeQuery();
                    if (rs.next() && rs.getInt(1) > 0) {
                        JOptionPane.showMessageDialog(this, "This user already leads another club!", "Error", JOptionPane.WARNING_MESSAGE);
                        conn.rollback();
                        return;
                    }
                }

                // Find current leader of selected club
                Integer oldLeaderId = null;
                try (PreparedStatement ps = conn.prepareStatement("SELECT leader_user_id FROM clubs WHERE id=?")) {
                    ps.setInt(1, clubId);
                    ResultSet rs = ps.executeQuery();
                    if (rs.next()) {
                        int val = rs.getInt("leader_user_id");
                        if (!rs.wasNull()) oldLeaderId = val;
                    }
                }

                // Demote old leader if exists
                if (oldLeaderId != null && oldLeaderId > 0) {
                    try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET role='MEMBER' WHERE id=?")) {
                        ps.setInt(1, oldLeaderId);
                        ps.executeUpdate();
                    }
                }

                // Promote new leader
                try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET role='LEADER' WHERE id=?")) {
                    ps.setInt(1, userId);
                    ps.executeUpdate();
                }

                // Update club leader
                try (PreparedStatement ps = conn.prepareStatement("UPDATE clubs SET leader_user_id=? WHERE id=?")) {
                    ps.setInt(1, userId);
                    ps.setInt(2, clubId);
                    ps.executeUpdate();
                }

                conn.commit();
                JOptionPane.showMessageDialog(this, "✅ " + userName + " has been promoted to LEADER!");
                loadUsers();

            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "❌ Failed to promote user: " + ex.getMessage());
            }
        }

        private void deleteUser() {
            int row = usersTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Please select a user to delete.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            int userId = (int) usersModel.getValueAt(row, 0);
            String userName = (String) usersModel.getValueAt(row, 1);

            int confirm = JOptionPane.showConfirmDialog(this, 
                "Are you sure you want to delete user '" + userName + "'?\nThis action cannot be undone.",
                "Confirm Deletion", JOptionPane.YES_NO_OPTION);
                
            if (confirm != JOptionPane.YES_OPTION) return;

            try (Connection conn = DBManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE id=?")) {
                ps.setInt(1, userId);
                int affected = ps.executeUpdate();
                
                if (affected > 0) {
                    JOptionPane.showMessageDialog(this, "✅ User deleted successfully!");
                    loadUsers();
                } else {
                    JOptionPane.showMessageDialog(this, "❌ Failed to delete user.");
                }
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "❌ Failed to delete user: " + ex.getMessage());
            }
        }

        private void showUserDetails() {
            int row = usersTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Please select a user to view details.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            int userId = (int) usersModel.getValueAt(row, 0);
            String userName = (String) usersModel.getValueAt(row, 1);

            try (Connection conn = DBManager.getConnection()) {
                StringBuilder details = new StringBuilder();
                details.append("👤 User Details for: ").append(userName).append("\n\n");

                // Get basic user info
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT email, role, created_at FROM users WHERE id=?")) {
                    ps.setInt(1, userId);
                    ResultSet rs = ps.executeQuery();
                    if (rs.next()) {
                        details.append("📧 Email: ").append(rs.getString("email")).append("\n");
                        details.append("🎯 Role: ").append(rs.getString("role")).append("\n");
                        details.append("📅 Joined: ").append(rs.getTimestamp("created_at")).append("\n\n");
                    }
                }

                // Get club leadership info
                details.append("🏢 Club Leadership:\n");
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT name FROM clubs WHERE leader_user_id=?")) {
                    ps.setInt(1, userId);
                    ResultSet rs = ps.executeQuery();
                    boolean hasLeadership = false;
                    while (rs.next()) {
                        hasLeadership = true;
                        details.append("• ").append(rs.getString("name")).append(" (Leader)\n");
                    }
                    if (!hasLeadership) {
                        details.append("• No club leadership\n");
                    }
                }

                // Get club memberships
                details.append("\n👥 Club Memberships:\n");
                try (PreparedStatement ps = conn.prepareStatement(
                        "SELECT c.name, m.status FROM memberships m JOIN clubs c ON m.club_id = c.id WHERE m.user_id=?")) {
                    ps.setInt(1, userId);
                    ResultSet rs = ps.executeQuery();
                    boolean hasMemberships = false;
                    while (rs.next()) {
                        hasMemberships = true;
                        details.append("• ").append(rs.getString("name"))
                               .append(" [").append(rs.getString("status")).append("]\n");
                    }
                    if (!hasMemberships) {
                        details.append("• No club memberships\n");
                    }
                }

                JTextArea textArea = new JTextArea(details.toString());
                textArea.setEditable(false);
                textArea.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 12));
                JScrollPane scrollPane = new JScrollPane(textArea);
                scrollPane.setPreferredSize(new Dimension(500, 300));
                
                JOptionPane.showMessageDialog(this, scrollPane, "User Details - " + userName, JOptionPane.INFORMATION_MESSAGE);

            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "❌ Failed to load user details: " + ex.getMessage());
            }
        }
    }

    private class EventsPanel extends JPanel {
        private DefaultTableModel eventsModel;
        private JTable eventsTable;

        public EventsPanel() {
            initializeUI();
        }

        private void initializeUI() {
            setLayout(new BorderLayout(10, 10));
            setBackground(LIGHT_CONTENT_BG);
            setBorder(new EmptyBorder(10, 10, 10, 10));

            JLabel header = new JLabel("Event Approvals");
            header.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 24));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            add(header, BorderLayout.NORTH);

            // Control panel - ONLY APPROVE BUTTON
            JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
            controlPanel.setBackground(LIGHT_CONTENT_BG);
            
            JButton approveBtn = createActionButton("✅ Approve Event", new Color(101, 163, 13));
            JButton refreshBtn = createActionButton("🔄 Refresh", new Color(100, 100, 100));

            approveBtn.addActionListener(e -> updateEventStatus("APPROVED"));
            refreshBtn.addActionListener(e -> loadEvents());

            controlPanel.add(approveBtn);
            controlPanel.add(refreshBtn);
            add(controlPanel, BorderLayout.NORTH);

            // Events table - REMOVED BUDGET AMOUNT COLUMN
            eventsModel = new DefaultTableModel(
                new Object[]{"ID", "Club", "Title", "Date", "Venue", "Status"}, 0
            ) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            
            eventsTable = new JTable(eventsModel);
            eventsTable.setRowHeight(35);
            eventsTable.getTableHeader().setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
            eventsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            
            JScrollPane scrollPane = new JScrollPane(eventsTable);
            scrollPane.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(200, 200, 200), 1, true),
                new EmptyBorder(5, 5, 5, 5)
            ));
            add(scrollPane, BorderLayout.CENTER);
        }

        private JButton createActionButton(String text, Color color) {
            JButton button = new JButton(text);
            button.setBackground(color);
            button.setForeground(Color.WHITE);
            button.setFocusPainted(false);
            button.setBorder(new EmptyBorder(8, 12, 8, 12));
            button.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
            return button;
        }

        public void loadEvents() {
            SwingWorker<List<Event>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<Event> doInBackground() {
                    // Get all events that need approval
                    return EventDAO.getUpcomingEvents(null);
                }

                @Override
                protected void done() {
                    try {
                        List<Event> events = get();
                        eventsModel.setRowCount(0);
                        for (Event event : events) {
                            // Show only pending events for approval - USING ONLY getBudgetStatus()
                            if ("PENDING".equals(event.getBudgetStatus())) {
                                eventsModel.addRow(new Object[]{
                                    event.getId(),
                                    event.getClubName(),
                                    event.getTitle(),
                                    event.getEventDate() != null ? event.getEventDate().toString() : "N/A",
                                    event.getVenue(),
                                    event.getBudgetStatus() // Use budgetStatus directly
                                });
                            }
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

        private void updateEventStatus(String status) {
            int row = eventsTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Please select an event to " + status.toLowerCase() + ".", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            int eventId = (int) eventsModel.getValueAt(row, 0);
            String eventTitle = (String) eventsModel.getValueAt(row, 2);

            try (Connection conn = DBManager.getConnection()) {
                String sql = "UPDATE events SET budget_status = ? WHERE id = ?";
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setString(1, status);
                    ps.setInt(2, eventId);
                    int affected = ps.executeUpdate();
                    
                    if (affected > 0) {
                        JOptionPane.showMessageDialog(this, "✅ Event " + status.toLowerCase() + " successfully!");
                        loadEvents();
                    } else {
                        JOptionPane.showMessageDialog(this, "❌ Failed to update event status.");
                    }
                }
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, "❌ Failed to update event: " + ex.getMessage());
            }
        }
    }

    private class BudgetsPanel extends JPanel {
        private DefaultTableModel budgetsModel;
        private JTable budgetsTable;

        public BudgetsPanel() {
            initializeUI();
        }

        private void initializeUI() {
            setLayout(new BorderLayout(10, 10));
            setBackground(LIGHT_CONTENT_BG);
            setBorder(new EmptyBorder(10, 10, 10, 10));

            JLabel header = new JLabel("Budget Management");
            header.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 24));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            add(header, BorderLayout.NORTH);

            // Control panel
            JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
            controlPanel.setBackground(LIGHT_CONTENT_BG);
            
            JButton approveBtn = createActionButton("✅ Approve", new Color(101, 163, 13));
            JButton rejectBtn = createActionButton("❌ Reject", new Color(220, 38, 38));
            JButton refreshBtn = createActionButton("🔄 Refresh", new Color(100, 100, 100));

            approveBtn.addActionListener(e -> updateBudgetStatus("APPROVED"));
            rejectBtn.addActionListener(e -> updateBudgetStatus("REJECTED"));
            refreshBtn.addActionListener(e -> loadBudgets());

            controlPanel.add(approveBtn);
            controlPanel.add(rejectBtn);
            controlPanel.add(refreshBtn);
            add(controlPanel, BorderLayout.NORTH);

            // Budgets table
            budgetsModel = new DefaultTableModel(
                new Object[]{"ID", "Club", "Event", "Amount", "Reason", "Status", "Requested"}, 0
            ) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            
            budgetsTable = new JTable(budgetsModel);
            budgetsTable.setRowHeight(35);
            budgetsTable.getTableHeader().setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
            budgetsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            
            JScrollPane scrollPane = new JScrollPane(budgetsTable);
            scrollPane.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(200, 200, 200), 1, true),
                new EmptyBorder(5, 5, 5, 5)
            ));
            add(scrollPane, BorderLayout.CENTER);
        }

        private JButton createActionButton(String text, Color color) {
            JButton button = new JButton(text);
            button.setBackground(color);
            button.setForeground(Color.WHITE);
            button.setFocusPainted(false);
            button.setBorder(new EmptyBorder(8, 12, 8, 12));
            button.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
            return button;
        }

        public void loadBudgets() {
            SwingWorker<List<Budget>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<Budget> doInBackground() {
                    return BudgetDAO.getAllBudgets();
                }

                @Override
                protected void done() {
                    try {
                        List<Budget> budgets = get();
                        budgetsModel.setRowCount(0);
                        for (Budget budget : budgets) {
                            budgetsModel.addRow(new Object[]{
                                budget.getId(),
                                budget.getClubName(),
                                budget.getEventTitle(),
                                String.format("R %.2f", budget.getAmountRequested()),
                                budget.getReason(),
                                budget.getStatus(),
                                budget.getCreatedAt() != null ? budget.getCreatedAt().toString() : "N/A"
                            });
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(BudgetsPanel.this, 
                            "Failed to load budgets: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        }

        private void updateBudgetStatus(String status) {
            int row = budgetsTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Please select a budget request to " + status.toLowerCase() + ".", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            int budgetId = (int) budgetsModel.getValueAt(row, 0);
            String eventName = (String) budgetsModel.getValueAt(row, 2);
            String clubName = (String) budgetsModel.getValueAt(row, 1);

            String rejectionReason = null;
            if ("REJECTED".equals(status)) {
                rejectionReason = JOptionPane.showInputDialog(this, 
                    "Enter reason for rejecting budget for '" + eventName + "':", 
                    "Rejection Reason", JOptionPane.PLAIN_MESSAGE);
                if (rejectionReason == null || rejectionReason.trim().isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Rejection cancelled - no reason provided.");
                    return;
                }
            }

            boolean success = BudgetDAO.updateBudgetStatus(budgetId, status, rejectionReason, currentAdmin.getId());
            if (success) {
                JOptionPane.showMessageDialog(this, "✅ Budget " + status.toLowerCase() + " successfully!");
                loadBudgets();
            } else {
                JOptionPane.showMessageDialog(this, "❌ Failed to update budget status.");
            }
        }
    }

    private class ManageClubsPanel extends JPanel {
        private DefaultTableModel clubsModel;
        private JTable clubsTable;
        private JComboBox<String> userDropdown;

        public ManageClubsPanel() {
            initializeUI();
        }

        private void initializeUI() {
            setLayout(new BorderLayout(10, 10));
            setBackground(LIGHT_CONTENT_BG);
            setBorder(new EmptyBorder(10, 10, 10, 10));

            JLabel header = new JLabel("Club Management");
            header.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 24));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            add(header, BorderLayout.NORTH);

            // Control panel
            JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
            controlPanel.setBackground(LIGHT_CONTENT_BG);
            
            userDropdown = new JComboBox<>();
            loadUsersIntoDropdown();
            
            JButton assignBtn = createActionButton("👑 Assign Leader", ACCENT_COLOR);
            JButton createBtn = createActionButton("➕ Create Club", new Color(101, 163, 13));
            JButton refreshBtn = createActionButton("🔄 Refresh", new Color(100, 100, 100));

            assignBtn.addActionListener(e -> assignLeaderToClub());
            createBtn.addActionListener(e -> createNewClub());
            refreshBtn.addActionListener(e -> {
                loadClubs();
                loadUsersIntoDropdown();
            });

            controlPanel.add(new JLabel("Assign Leader:"));
            controlPanel.add(userDropdown);
            controlPanel.add(assignBtn);
            controlPanel.add(createBtn);
            controlPanel.add(refreshBtn);
            add(controlPanel, BorderLayout.NORTH);

            // Clubs table
            clubsModel = new DefaultTableModel(
                new Object[]{"ID", "Name", "Category", "Leader", "Status", "Members"}, 0
            ) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            
            clubsTable = new JTable(clubsModel);
            clubsTable.setRowHeight(35);
            clubsTable.getTableHeader().setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
            clubsTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            
            JScrollPane scrollPane = new JScrollPane(clubsTable);
            scrollPane.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(200, 200, 200), 1, true),
                new EmptyBorder(5, 5, 5, 5)
            ));
            add(scrollPane, BorderLayout.CENTER);

            loadClubs();
        }

        private JButton createActionButton(String text, Color color) {
            JButton button = new JButton(text);
            button.setBackground(color);
            button.setForeground(Color.WHITE);
            button.setFocusPainted(false);
            button.setBorder(new EmptyBorder(8, 12, 8, 12));
            button.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
            return button;
        }

        public void loadClubs() {
            SwingWorker<List<Club>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<Club> doInBackground() {
                    return ClubDAO.getClubs(null);
                }

                @Override
                protected void done() {
                    try {
                        List<Club> clubs = get();
                        clubsModel.setRowCount(0);
                        for (Club club : clubs) {
                            int memberCount = 0; // You might want to get actual member count from MembershipDAO
                            clubsModel.addRow(new Object[]{
                                club.getId(),
                                club.getName(),
                                club.getCategory(),
                                club.getLeaderName() != null ? club.getLeaderName() : "None",
                                club.getStatus(),
                                memberCount
                            });
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(ManageClubsPanel.this, 
                            "Failed to load clubs: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        }

        private void loadUsersIntoDropdown() {
            userDropdown.removeAllItems();
            SwingWorker<List<User>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<User> doInBackground() {
                    return UserDAO.getUsersByRole("MEMBER");
                }

                @Override
                protected void done() {
                    try {
                        List<User> users = get();
                        for (User user : users) {
                            userDropdown.addItem(user.getId() + " - " + user.getFullname() + " (" + user.getEmail() + ")");
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
            };
            worker.execute();
        }

        private void assignLeaderToClub() {
            int row = clubsTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Please select a club first.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            String selectedUser = (String) userDropdown.getSelectedItem();
            if (selectedUser == null || selectedUser.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please select a user to assign as leader.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            int clubId = (int) clubsModel.getValueAt(row, 0);
            String clubName = (String) clubsModel.getValueAt(row, 1);
            int userId = Integer.parseInt(selectedUser.split(" - ")[0]);
            String userName = selectedUser.split(" - ")[1].split(" \\(")[0];

            int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to assign " + userName + " as leader of " + clubName + "?",
                "Confirm Assignment", JOptionPane.YES_NO_OPTION);
                
            if (confirm != JOptionPane.YES_OPTION) return;

            boolean success = ClubDAO.assignLeaderToClub(clubId, userId);
            if (success) {
                JOptionPane.showMessageDialog(this, "✅ Leader assigned successfully!");
                loadClubs();
                loadUsersIntoDropdown();
            } else {
                JOptionPane.showMessageDialog(this, "❌ Failed to assign leader.");
            }
        }

        private void createNewClub() {
            JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
            JTextField nameField = new JTextField();
            JTextField categoryField = new JTextField();
            JTextArea missionArea = new JTextArea(3, 30);
            missionArea.setLineWrap(true);
            missionArea.setWrapStyleWord(true);

            form.add(new JLabel("Club Name:"));
            form.add(nameField);
            form.add(new JLabel("Category:"));
            form.add(categoryField);
            form.add(new JLabel("Mission:"));
            form.add(new JScrollPane(missionArea));

            int result = JOptionPane.showConfirmDialog(this, form, "Create New Club", JOptionPane.OK_CANCEL_OPTION);
            if (result != JOptionPane.OK_OPTION) return;

            String name = nameField.getText().trim();
            String category = categoryField.getText().trim();
            String mission = missionArea.getText().trim();

            if (name.isEmpty() || category.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Club name and category are required.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            boolean success = ClubDAO.createClub(name, category, mission, null);
            if (success) {
                JOptionPane.showMessageDialog(this, "✅ Club created successfully!");
                loadClubs();
            } else {
                JOptionPane.showMessageDialog(this, "❌ Failed to create club.");
            }
        }
    }

    private class ReportsPanel extends JPanel {
        private DefaultTableModel reportsModel;
        private JTable reportsTable;
        private JComboBox<Club> clubSelector;

        public ReportsPanel() {
            initializeUI();
        }

        private void initializeUI() {
            setLayout(new BorderLayout(10, 10));
            setBackground(LIGHT_CONTENT_BG);
            setBorder(new EmptyBorder(10, 10, 10, 10));

            JLabel header = new JLabel("Analytics & Reports");
            header.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 24));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            add(header, BorderLayout.NORTH);

            // Control panel - ADDED PDF EXPORT BUTTON
            JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
            controlPanel.setBackground(LIGHT_CONTENT_BG);
            
            clubSelector = new JComboBox<>();
            clubSelector.addItem(new Club(0, "All Clubs", "", ""));
            loadClubsIntoSelector();
            
            JButton loadBtn = createActionButton("📊 Load Report", ACCENT_COLOR);
            JButton chartBtn = createActionButton("📈 Show Charts", new Color(255, 193, 7));
            JButton exportCsvBtn = createActionButton("💾 Export CSV", new Color(101, 163, 13));
            JButton exportPdfBtn = createActionButton("📄 Export PDF", new Color(139, 69, 19)); // Brown color for PDF

            loadBtn.addActionListener(e -> loadReports());
            chartBtn.addActionListener(e -> showCharts());
            exportCsvBtn.addActionListener(e -> exportToCSV());
            exportPdfBtn.addActionListener(e -> exportToPDF());

            controlPanel.add(new JLabel("Select Club:"));
            controlPanel.add(clubSelector);
            controlPanel.add(loadBtn);
            controlPanel.add(chartBtn);
            controlPanel.add(exportCsvBtn);
            controlPanel.add(exportPdfBtn);
            add(controlPanel, BorderLayout.NORTH);

            // Reports table - UPDATED COLUMNS
            reportsModel = new DefaultTableModel(
                new Object[]{"Club", "Event", "Approved Budget", "Actual Spent", "Variance", "Status"}, 0
            ) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            
            reportsTable = new JTable(reportsModel);
            reportsTable.setRowHeight(35);
            reportsTable.getTableHeader().setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
            
            JScrollPane scrollPane = new JScrollPane(reportsTable);
            scrollPane.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(200, 200, 200), 1, true),
                new EmptyBorder(5, 5, 5, 5)
            ));
            add(scrollPane, BorderLayout.CENTER);

            // Load reports initially for all clubs
            loadReports();
        }

        private JButton createActionButton(String text, Color color) {
            JButton button = new JButton(text);
            button.setBackground(color);
            button.setForeground(Color.WHITE);
            button.setFocusPainted(false);
            button.setBorder(new EmptyBorder(8, 12, 8, 12));
            button.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
            return button;
        }

        private void loadClubsIntoSelector() {
            SwingWorker<List<Club>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<Club> doInBackground() {
                    return ClubDAO.getClubs(null);
                }

                @Override
                protected void done() {
                    try {
                        List<Club> clubs = get();
                        for (Club club : clubs) {
                            clubSelector.addItem(club);
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
            };
            worker.execute();
        }

        public void loadReports() {
            Club selectedClub = (Club) clubSelector.getSelectedItem();
            if (selectedClub == null) return;

            SwingWorker<List<Event>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<Event> doInBackground() {
                    if (selectedClub.getId() == 0) {
                        // Get all approved events from all clubs
                        return EventDAO.getApprovedBudgetEventsForAllClubs();
                    } else {
                        // Get approved events for specific club
                        return EventDAO.getApprovedBudgetEvents(selectedClub.getId());
                    }
                }

                @Override
                protected void done() {
                    try {
                        List<Event> events = get();
                        reportsModel.setRowCount(0);
                        
                        for (Event event : events) {
                            double approved = event.getApprovedBudget();
                            double spent = event.getActualSpent();
                            double variance = approved - spent;
                            
                            String status;
                            if (variance > 0) {
                                status = "✅ Under Budget";
                            } else if (variance < 0) {
                                status = "❌ Over Budget";
                            } else {
                                status = "⚪ On Budget";
                            }
                            
                            // FIX: Get club name properly
                            String clubName = event.getClubName();
                            if (clubName == null || clubName.trim().isEmpty()) {
                                // Try to get club name from the club ID
                                clubName = getClubNameById(event.getClubId());
                                if (clubName == null) {
                                    clubName = "Club ID: " + event.getClubId();
                                }
                            }
                            
                            reportsModel.addRow(new Object[]{
                                clubName,
                                event.getTitle(),
                                String.format("R %.2f", approved),
                                String.format("R %.2f", spent),
                                String.format("R %.2f", variance),
                                status
                            });
                        }
                        
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(ReportsPanel.this, 
                            "Failed to load reports: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        }

        // Helper method to get club name by ID
        private String getClubNameById(Integer clubId) {
            if (clubId == null) return null;
            
            try (Connection conn = DBManager.getConnection();
                 PreparedStatement ps = conn.prepareStatement("SELECT name FROM clubs WHERE id = ?")) {
                ps.setInt(1, clubId);
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    return rs.getString("name");
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            return null;
        }

        private void showCharts() {
            Club selectedClub = (Club) clubSelector.getSelectedItem();
            if (selectedClub == null) return;

            JDialog chartDialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), 
                "Budget Analytics - " + selectedClub.getName(), true);
            chartDialog.setLayout(new BorderLayout());
            chartDialog.setSize(800, 600);
            chartDialog.setLocationRelativeTo(this);

            DefaultCategoryDataset dataset = new DefaultCategoryDataset();

            if (selectedClub.getId() == 0) {
                // Chart for all clubs
                for (int i = 0; i < reportsModel.getRowCount(); i++) {
                    String clubName = (String) reportsModel.getValueAt(i, 0);
                    String approvedStr = ((String) reportsModel.getValueAt(i, 2)).replace("R", "").trim();
                    String spentStr = ((String) reportsModel.getValueAt(i, 3)).replace("R", "").trim();
                    
                    try {
                        double approved = Double.parseDouble(approvedStr);
                        double spent = Double.parseDouble(spentStr);
                        
                        dataset.addValue(approved, "Approved Budget", clubName);
                        dataset.addValue(spent, "Actual Spent", clubName);
                    } catch (NumberFormatException e) {
                        // Skip invalid data
                    }
                }
            } else {
                // Chart for specific club
                double totalApproved = 0;
                double totalSpent = 0;
                
                for (int i = 0; i < reportsModel.getRowCount(); i++) {
                    String approvedStr = ((String) reportsModel.getValueAt(i, 2)).replace("R", "").trim();
                    String spentStr = ((String) reportsModel.getValueAt(i, 3)).replace("R", "").trim();
                    
                    try {
                        totalApproved += Double.parseDouble(approvedStr);
                        totalSpent += Double.parseDouble(spentStr);
                    } catch (NumberFormatException e) {
                        // Skip invalid data
                    }
                }
                
                dataset.addValue(totalApproved, "Budget", "Total Approved");
                dataset.addValue(totalSpent, "Budget", "Total Spent");
                
                // Add variance
                double variance = totalApproved - totalSpent;
                dataset.addValue(Math.abs(variance), "Budget", variance >= 0 ? "Under Budget" : "Over Budget");
            }

            JFreeChart chart = ChartFactory.createBarChart(
                "Budget Analysis - " + selectedClub.getName(),
                selectedClub.getId() == 0 ? "Clubs" : "Categories",
                "Amount (R)",
                dataset,
                PlotOrientation.VERTICAL,
                true, true, false
            );

            ChartPanel chartPanel = new ChartPanel(chart);
            chartDialog.add(chartPanel, BorderLayout.CENTER);
            chartDialog.setVisible(true);
        }

        private void exportToCSV() {
            Club selectedClub = (Club) clubSelector.getSelectedItem();
            if (selectedClub == null) return;

            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Export Report to CSV");
            String defaultName = "financial_reports_" + 
                (selectedClub.getId() == 0 ? "all_clubs" : selectedClub.getName().replace(" ", "_").toLowerCase()) + ".csv";
            fileChooser.setSelectedFile(new File(defaultName));
            
            if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try (PrintWriter writer = new PrintWriter(new FileWriter(fileChooser.getSelectedFile(), StandardCharsets.UTF_8))) {
                    // Write headers
                    for (int i = 0; i < reportsModel.getColumnCount(); i++) {
                        writer.write(reportsModel.getColumnName(i));
                        if (i < reportsModel.getColumnCount() - 1) writer.write(",");
                    }
                    writer.write("\n");
                    
                    // Write data
                    for (int row = 0; row < reportsModel.getRowCount(); row++) {
                        for (int col = 0; col < reportsModel.getColumnCount(); col++) {
                            String value = reportsModel.getValueAt(row, col).toString();
                            // Escape CSV special characters
                            if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
                                value = "\"" + value.replace("\"", "\"\"") + "\"";
                            }
                            writer.write(value);
                            if (col < reportsModel.getColumnCount() - 1) writer.write(",");
                        }
                        writer.write("\n");
                    }
                    
                    JOptionPane.showMessageDialog(this, "✅ CSV report exported successfully!");
                } catch (Exception ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(this, "❌ Failed to export CSV: " + ex.getMessage());
                }
            }
        }

        private void exportToPDF() {
            Club selectedClub = (Club) clubSelector.getSelectedItem();
            if (selectedClub == null) return;

            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Export Report to PDF");
            String defaultName = "financial_reports_" + 
                (selectedClub.getId() == 0 ? "all_clubs" : selectedClub.getName().replace(" ", "_").toLowerCase()) + ".pdf";
            fileChooser.setSelectedFile(new File(defaultName));
            
            if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try {
                    generatePDFReport(fileChooser.getSelectedFile(), selectedClub);
                    JOptionPane.showMessageDialog(this, "✅ PDF report exported successfully!");
                } catch (Exception ex) {
                    ex.printStackTrace();
                    JOptionPane.showMessageDialog(this, "❌ Failed to export PDF: " + ex.getMessage());
                }
            }
        }

        private void generatePDFReport(File file, Club selectedClub) throws Exception {
            // Create PDF document using iText
            com.itextpdf.text.Document document = new com.itextpdf.text.Document();
            com.itextpdf.text.pdf.PdfWriter.getInstance(document, new java.io.FileOutputStream(file));
            document.open();
            
            // Add title
            com.itextpdf.text.Font titleFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 18, com.itextpdf.text.Font.BOLD);
            com.itextpdf.text.Paragraph title = new com.itextpdf.text.Paragraph(
                "CLUBCONNECT FINANCIAL REPORT - " + selectedClub.getName(), titleFont);
            title.setAlignment(com.itextpdf.text.Element.ALIGN_CENTER);
            title.setSpacingAfter(20);
            document.add(title);
            
            // Add report info
            com.itextpdf.text.Font infoFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 10);
            com.itextpdf.text.Paragraph reportInfo = new com.itextpdf.text.Paragraph();
            reportInfo.add(new com.itextpdf.text.Chunk("Generated: " + new java.util.Date() + "\n", infoFont));
            reportInfo.add(new com.itextpdf.text.Chunk("Total Records: " + reportsModel.getRowCount() + "\n\n", infoFont));
            document.add(reportInfo);
            
            // Create table
            com.itextpdf.text.pdf.PdfPTable pdfTable = new com.itextpdf.text.pdf.PdfPTable(reportsModel.getColumnCount());
            pdfTable.setWidthPercentage(100);
            
            // Add header row
            com.itextpdf.text.Font headerFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 10, com.itextpdf.text.Font.BOLD);
            for (int i = 0; i < reportsModel.getColumnCount(); i++) {
                com.itextpdf.text.pdf.PdfPCell headerCell = new com.itextpdf.text.pdf.PdfPCell(
                    new com.itextpdf.text.Phrase(reportsModel.getColumnName(i), headerFont));
                headerCell.setBackgroundColor(com.itextpdf.text.BaseColor.LIGHT_GRAY);
                headerCell.setPadding(5);
                pdfTable.addCell(headerCell);
            }
            
            // Add data rows
            com.itextpdf.text.Font dataFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 9);
            for (int row = 0; row < reportsModel.getRowCount(); row++) {
                for (int col = 0; col < reportsModel.getColumnCount(); col++) {
                    String value = reportsModel.getValueAt(row, col).toString();
                    com.itextpdf.text.pdf.PdfPCell cell = new com.itextpdf.text.pdf.PdfPCell(
                        new com.itextpdf.text.Phrase(value, dataFont));
                    cell.setPadding(5);
                    pdfTable.addCell(cell);
                }
            }
            
            document.add(pdfTable);
            
            // Add summary
            document.add(new com.itextpdf.text.Paragraph("\n"));
            com.itextpdf.text.Paragraph summary = new com.itextpdf.text.Paragraph(
                "End of Report - Generated by ClubConnect Admin System", infoFont);
            summary.setAlignment(com.itextpdf.text.Element.ALIGN_CENTER);
            document.add(summary);
            
            document.close();
        }
    }

    private class NotificationsPanel extends JPanel {
        private JTextArea notificationArea;
        private JTextField messageField;

        public NotificationsPanel() {
            initializeUI();
        }

        private void initializeUI() {
            setLayout(new BorderLayout(10, 10));
            setBackground(LIGHT_CONTENT_BG);
            setBorder(new EmptyBorder(10, 10, 10, 10));

            JLabel header = new JLabel("System Notifications");
            header.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 24));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            add(header, BorderLayout.NORTH);

            // Send notification panel
            JPanel sendPanel = new JPanel(new BorderLayout(10, 10));
            sendPanel.setBorder(BorderFactory.createTitledBorder("Send Global Notification"));
            
            messageField = new JTextField();
            JButton sendBtn = createActionButton("📤 Send to All", ACCENT_COLOR);
            
            sendBtn.addActionListener(e -> sendGlobalNotification());
            messageField.addActionListener(e -> sendGlobalNotification());

            sendPanel.add(new JLabel("Message:"), BorderLayout.NORTH);
            sendPanel.add(messageField, BorderLayout.CENTER);
            sendPanel.add(sendBtn, BorderLayout.EAST);
            
            add(sendPanel, BorderLayout.NORTH);

            // Notifications display area
            notificationArea = new JTextArea(15, 50);
            notificationArea.setEditable(false);
            notificationArea.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 12));
            notificationArea.setLineWrap(true);
            notificationArea.setWrapStyleWord(true);
            
            JScrollPane scrollPane = new JScrollPane(notificationArea);
            scrollPane.setBorder(BorderFactory.createTitledBorder("Recent Notifications"));
            scrollPane.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(200, 200, 200), 1, true),
                new EmptyBorder(5, 5, 5, 5)
            ));
            
            add(scrollPane, BorderLayout.CENTER);

            // Refresh button
            JPanel refreshPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton refreshBtn = createActionButton("🔄 Refresh", new Color(100, 100, 100));
            refreshBtn.addActionListener(e -> loadNotifications());
            refreshPanel.add(refreshBtn);
            add(refreshPanel, BorderLayout.SOUTH);

            loadNotifications();
        }

        private JButton createActionButton(String text, Color color) {
            JButton button = new JButton(text);
            button.setBackground(color);
            button.setForeground(Color.WHITE);
            button.setFocusPainted(false);
            button.setBorder(new EmptyBorder(8, 12, 8, 12));
            button.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 12));
            return button;
        }

        public void loadNotifications() {
            SwingWorker<java.util.List<Notification>, Void> worker = new SwingWorker<java.util.List<Notification>, Void>() {
                @Override
                protected java.util.List<Notification> doInBackground() {
                    return NotificationDAO.getAllNotifications();
                }

                @Override
                protected void done() {
                    try {
                        java.util.List<Notification> notifications = get();
                        StringBuilder sb = new StringBuilder();
                        
                        for (Notification notification : notifications) {
                            String timestamp = notification.getCreatedAt() != null ? 
                                notification.getCreatedAt().toString().substring(0, 16) : "Unknown";
                            String target = notification.getClubId() != null ? 
                                "Club " + notification.getClubId() : "Global";
                            
                            sb.append("[").append(timestamp).append("] [").append(target).append("]\n")
                              .append(notification.getMessage()).append("\n")
                              .append("―".repeat(50)).append("\n\n");
                        }
                        
                        if (notifications.isEmpty()) {
                            sb.append("No system notifications.");
                        }
                        
                        notificationArea.setText(sb.toString());
                        notificationArea.setCaretPosition(0);
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        notificationArea.setText("Failed to load notifications: " + ex.getMessage());
                    }
                }
            };
            worker.execute();
        }

        private void sendGlobalNotification() {
            String message = messageField.getText().trim();
            if (message.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter a message.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            boolean success = NotificationDAO.sendGlobalNotification(message);
            if (success) {
                messageField.setText("");
                JOptionPane.showMessageDialog(this, "✅ Global notification sent successfully!");
                loadNotifications();
            } else {
                JOptionPane.showMessageDialog(this, "❌ Failed to send notification.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    // Navigation button listener
    private class AdminNavButtonListener implements ActionListener {
        private final String buttonText;
        
        public AdminNavButtonListener(String text) {
            this.buttonText = text;
        }
        
        @Override
        public void actionPerformed(ActionEvent e) {
            switch (buttonText) {
                case "👥 User Management":
                    contentLayout.show(contentPanel, "USERS");
                    usersPanel.loadUsers();
                    break;
                case "📅 Event Approvals":
                    contentLayout.show(contentPanel, "EVENTS");
                    eventsPanel.loadEvents();
                    break;
                case "💰 Budget Management":
                    contentLayout.show(contentPanel, "BUDGETS");
                    budgetsPanel.loadBudgets();
                    break;
                case "🏢 Club Management":
                    contentLayout.show(contentPanel, "CLUBS");
                    manageClubsPanel.loadClubs();
                    break;
                case "📈 Analytics & Reports":
                    contentLayout.show(contentPanel, "REPORTS");
                    reportsPanel.loadReports();
                    break;
                case "🔔 System Notifications":
                    contentLayout.show(contentPanel, "NOTIFICATIONS");
                    notificationsPanel.loadNotifications();
                    break;
            }
        }
    }
}