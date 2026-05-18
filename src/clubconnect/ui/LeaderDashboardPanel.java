package clubconnect.ui;

import clubconnect.dao.BudgetDAO;
import clubconnect.dao.NotificationDAO;
import clubconnect.dao.ClubDAO;
import clubconnect.dao.EventDAO;
import clubconnect.dao.MembershipDAO;
import clubconnect.dao.UserDAO;
import clubconnect.dao.DiscussionDAO;
import clubconnect.dao.RoomDAO;
import clubconnect.db.DBManager;
import clubconnect.model.Club;
import clubconnect.model.Event;
import clubconnect.model.User;
import clubconnect.model.Notification;
import clubconnect.model.Room;
import clubconnect.model.Discussion;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Ellipse2D;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.ArrayList;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;

import org.mindrot.jbcrypt.BCrypt;

public class LeaderDashboardPanel extends JPanel {
    private final User leader;
    private Club myClub;
    
    private JPanel sidebarPanel;
    private JPanel contentPanel;
    private CardLayout contentLayout;
    
    private OverviewPanel overviewPanel;
    private MembersPanel membersPanel;
    private EventsPanel eventsPanel;
    private BudgetsPanel budgetsPanel;
    private DiscussionPanel discussionPanel;
    private NotificationsPanel notificationsPanel;
    private ReportsPanel reportsPanel;
    private MyClubsPanel myClubsPanel;
    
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
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    public LeaderDashboardPanel(User leader) {
        this.leader = leader;
        this.myClub = ClubDAO.getClubByLeaderId(leader.getId());
        initializeUI();
    }

    private void initializeUI() {
        setLayout(new BorderLayout());
        setBackground(LIGHT_CONTENT_BG);
        
        createHeader();
        createSidebar();
        createContentArea();
        
        add(contentPanel, BorderLayout.CENTER);
        loadInitialData();
    }

    private void createHeader() {
        JPanel headerPanel = new JPanel(new BorderLayout());
        headerPanel.setBackground(HEADER_BG);
        headerPanel.setBorder(new EmptyBorder(15, 25, 15, 25));
        headerPanel.setPreferredSize(new Dimension(getWidth(), 70));

        JLabel welcomeLabel = new JLabel("Welcome, Leader " + leader.getFullname() + "! 👑");
        welcomeLabel.setForeground(Color.WHITE);
        welcomeLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
        headerPanel.add(welcomeLabel, BorderLayout.WEST);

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

        JPanel profileSection = createProfileSection();
        sidebarPanel.add(profileSection, BorderLayout.NORTH);

        JPanel navPanel = new JPanel();
        navPanel.setLayout(new BoxLayout(navPanel, BoxLayout.Y_AXIS));
        navPanel.setOpaque(false);
        navPanel.setBorder(new EmptyBorder(30, 0, 0, 0));

        String[] navItems = {
            "📊 Overview", "👥 Members", "📅 Events & Calendar",
            "💰 Budget Management", "💬 Discussion Board", "🔔 Notifications",
            "📈 Financial Reports", "🏢 My Club Info"
        };

        for (String item : navItems) {
            JButton navButton = createNavButton(item);
            navButton.addActionListener(new LeaderNavButtonListener(item));
            navPanel.add(navButton);
            navPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        }

        navPanel.add(Box.createVerticalGlue());
        JButton logoutBtn = createLogoutButton();
        navPanel.add(logoutBtn);

        JScrollPane navScroll = new JScrollPane(navPanel);
        navScroll.setBorder(null);
        navScroll.setOpaque(false);
        navScroll.getViewport().setOpaque(false);
        navScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        
        sidebarPanel.add(navScroll, BorderLayout.CENTER);
        add(sidebarPanel, BorderLayout.WEST);
    }

    private JButton createNavButton(String text) {
        JButton button = new JButton(text);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(260, 45));
        button.setPreferredSize(new Dimension(260, 45));
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setFont(new Font("SansSerif", Font.PLAIN, 14));
        button.setForeground(new Color(55, 65, 81));
        button.setBackground(LIGHT_SIDEBAR_BG);
        button.setBorder(new EmptyBorder(12, 20, 12, 20));
        button.setFocusPainted(false);
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));

        button.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                button.setBackground(LIGHT_HOVER_COLOR);
            }
            public void mouseExited(MouseEvent e) {
                button.setBackground(LIGHT_SIDEBAR_BG);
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
        // Clear any session data if you have session management
        // UserSession.clear(); // Uncomment if you have session management
        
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
    // Here are the most common approaches:
    
    // Approach 1: If you have a main application class that manages windows
    // ClubConnectApp.showLoginFrame();
    
    // Approach 2: Create a new login frame directly
    EventQueue.invokeLater(() -> {
        try {
            // Replace with your actual login form class
            LoginFrame loginFrame = new LoginFrame();
            loginFrame.setVisible(true);
            loginFrame.setLocationRelativeTo(null); // Center on screen
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, 
                "Cannot open login form. Application will exit.", 
                "Error", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    });
}

    private void createContentArea() {
        contentPanel = new JPanel();
        contentLayout = new CardLayout();
        contentPanel.setLayout(contentLayout);
        contentPanel.setBackground(LIGHT_CONTENT_BG);
        contentPanel.setBorder(new EmptyBorder(25, 25, 25, 25));

        overviewPanel = new OverviewPanel();
        membersPanel = new MembersPanel();
        eventsPanel = new EventsPanel();
        budgetsPanel = new BudgetsPanel();
        discussionPanel = new DiscussionPanel();
        notificationsPanel = new NotificationsPanel();
        reportsPanel = new ReportsPanel();
        myClubsPanel = new MyClubsPanel();

        contentPanel.add(createStyledPanel(overviewPanel), "OVERVIEW");
        contentPanel.add(createStyledPanel(membersPanel), "MEMBERS");
        contentPanel.add(createStyledPanel(eventsPanel), "EVENTS");
        contentPanel.add(createStyledPanel(budgetsPanel), "BUDGETS");
        contentPanel.add(createStyledPanel(discussionPanel), "DISCUSSION");
        contentPanel.add(createStyledPanel(notificationsPanel), "NOTIFICATIONS");
        contentPanel.add(createStyledPanel(reportsPanel), "REPORTS");
        contentPanel.add(createStyledPanel(myClubsPanel), "MYCLUBS");

        contentLayout.show(contentPanel, "OVERVIEW");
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
                overviewPanel.loadOverview();
                membersPanel.loadMembers();
                eventsPanel.loadEvents();
                budgetsPanel.loadBudgets();
                return null;
            }
        };
        worker.execute();
    }
private JPanel createProfileSection() {
    JPanel profilePanel = new JPanel();
    profilePanel.setLayout(new BoxLayout(profilePanel, BoxLayout.Y_AXIS));
    profilePanel.setOpaque(false);
    profilePanel.setAlignmentX(Component.CENTER_ALIGNMENT);  // Changed to center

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
            if (leader.getProfilePhoto() != null && !leader.getProfilePhoto().isEmpty()) {
                File photoFile = new File(leader.getProfilePhoto());
                if (photoFile.exists()) {
                    try {
                        // Load and draw the actual photo
                        ImageIcon photoIcon = new ImageIcon(leader.getProfilePhoto());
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
            String initial = leader.getFullname() != null && !leader.getFullname().isEmpty() 
                ? leader.getFullname().substring(0, 1).toUpperCase() 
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

    JLabel nameLabel = new JLabel(leader.getFullname());
    nameLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
    nameLabel.setForeground(new Color(31, 41, 55));
    nameLabel.setAlignmentX(Component.CENTER_ALIGNMENT);  // Centered

    JLabel roleLabel = new JLabel("Club Leader");
    roleLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
    roleLabel.setForeground(new Color(107, 114, 128));
    roleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);  // Centered

    JButton editProfileBtn = new JButton("✏️ Edit Profile");
    editProfileBtn.setAlignmentX(Component.CENTER_ALIGNMENT);  // Centered
    editProfileBtn.setMaximumSize(new Dimension(120, 30));
    editProfileBtn.setFont(new Font("SansSerif", Font.PLAIN, 11));
    editProfileBtn.setBackground(new Color(243, 244, 246));
    editProfileBtn.setForeground(new Color(55, 65, 81));
    editProfileBtn.setBorder(BorderFactory.createCompoundBorder(
        new LineBorder(new Color(209, 213, 219), 1),
        new EmptyBorder(4, 8, 4, 8)
    ));
    editProfileBtn.setFocusPainted(false);
    editProfileBtn.setCursor(new Cursor(Cursor.HAND_CURSOR));
    editProfileBtn.addActionListener(e -> showProfileEditor());

    profilePanel.add(photoPanel);
    profilePanel.add(Box.createRigidArea(new Dimension(0, 10)));
    profilePanel.add(nameLabel);
    profilePanel.add(Box.createRigidArea(new Dimension(0, 5)));
    profilePanel.add(roleLabel);
    profilePanel.add(Box.createRigidArea(new Dimension(0, 10)));
    profilePanel.add(editProfileBtn);

    return profilePanel;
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
            String newFileName = "user_" + leader.getId() + "_" + System.currentTimeMillis() + "." + fileExtension;
            File destinationFile = new File(photosDir, newFileName);
            
            try {
                // Copy the file to the profile_photos directory
                Files.copy(selectedFile.toPath(), destinationFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                
                // Update the user's profile photo path in the database
                String relativePath = "profile_photos/" + newFileName;
                boolean success = UserDAO.updateUserPhoto(leader.getId(), relativePath);
                
                if (success) {
                    // Update the leader object
                    leader.setProfilePhoto(relativePath);
                    
                    // Refresh the profile section
                    recreateSidebar();
                    
                    JOptionPane.showMessageDialog(this, 
                        "✅ Profile photo updated successfully!", 
                        "Success", JOptionPane.INFORMATION_MESSAGE);
                } else {
                    JOptionPane.showMessageDialog(this, 
                        "❌ Failed to update profile photo in database.", 
                        "Error", JOptionPane.ERROR_MESSAGE);
                }
                
            } catch (IOException ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(this, 
                    "❌ Error copying photo file: " + ex.getMessage(), 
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

        JTextField nameField = new JTextField(leader.getFullname());
        JTextField emailField = new JTextField(leader.getEmail());
        JPasswordField currentPassField = new JPasswordField();
        JPasswordField newPassField = new JPasswordField();
        JPasswordField confirmPassField = new JPasswordField();

        editorPanel.add(createFormField("Full Name:", nameField));
        editorPanel.add(Box.createRigidArea(new Dimension(0, 10)));
        editorPanel.add(createFormField("Email:", emailField));
        editorPanel.add(Box.createRigidArea(new Dimension(0, 20)));

        editorPanel.add(new JLabel("Change Password (leave blank to keep current):"));
        editorPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        editorPanel.add(createPasswordField("Current Password:", currentPassField));
        editorPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        editorPanel.add(createPasswordField("New Password:", newPassField));
        editorPanel.add(Box.createRigidArea(new Dimension(0, 5)));
        editorPanel.add(createPasswordField("Confirm New Password:", confirmPassField));

        JPanel buttonPanel = new JPanel(new FlowLayout());
        JButton saveBtn = new JButton("Save Changes");
        JButton cancelBtn = new JButton("Cancel");
        
        saveBtn.addActionListener(e -> {
            String newName = nameField.getText().trim();
            String newEmail = emailField.getText().trim();
            String currentPass = new String(currentPassField.getPassword());
            String newPass = new String(newPassField.getPassword());
            String confirmPass = new String(confirmPassField.getPassword());
            
            if (newName.isEmpty() || newEmail.isEmpty()) {
                JOptionPane.showMessageDialog(editorDialog, "Name and email cannot be empty!", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            
            boolean changingPassword = !newPass.isEmpty() || !confirmPass.isEmpty() || !currentPass.isEmpty();
            
            if (changingPassword) {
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
            
            boolean success;
            if (changingPassword) {
                success = updateProfileWithPassword(leader.getId(), newName, newEmail, currentPass, newPass);
            } else {
                success = updateProfileWithoutPassword(leader.getId(), newName, newEmail);
            }
            
            if (success) {
                leader.setFullname(newName);
                leader.setEmail(newEmail);
                
                JOptionPane.showMessageDialog(editorDialog, 
                    "Profile updated successfully!\nYou can now login with your new credentials.", 
                    "Success", JOptionPane.INFORMATION_MESSAGE);
                editorDialog.dispose();
                recreateSidebar();
            } else {
                JOptionPane.showMessageDialog(editorDialog, 
                    "Failed to update profile. Please check your current password.", 
                    "Error", JOptionPane.ERROR_MESSAGE);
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

    private boolean updateProfileWithoutPassword(int userId, String newName, String newEmail) {
        return UserDAO.updateProfile(userId, newName, newEmail);
    }

    private boolean updateProfileWithPassword(int userId, String newName, String newEmail, String currentPass, String newPass) {
        if (!verifyCurrentPassword(userId, currentPass)) {
            return false;
        }
        return UserDAO.updateUserProfile(userId, newName, newEmail, newPass);
    }

    private boolean verifyCurrentPassword(int userId, String currentPassword) {
        try (Connection conn = DBManager.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT password_hash FROM users WHERE id = ?")) {
            
            ps.setInt(1, userId);
            ResultSet rs = ps.executeQuery();
            
            if (rs.next()) {
                String storedHash = rs.getString("password_hash");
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

    private class OverviewPanel extends JPanel {
        private JLabel lblClubName = new JLabel();
        private JTextArea taMission = new JTextArea();
        private JLabel lblMemberCount = new JLabel("0");
        private JLabel lblUpcomingEvents = new JLabel("0");
        private JLabel lblPendingRequests = new JLabel("0");
        private JLabel lblBudgetRequests = new JLabel("0");

        public OverviewPanel() {
            initializeUI();
        }

        private void initializeUI() {
            setLayout(new BorderLayout(10, 10));
            setBackground(LIGHT_CONTENT_BG);
            setBorder(new EmptyBorder(10, 10, 10, 10));

            JLabel header = new JLabel("Club Overview");
            header.setFont(new Font("SansSerif", Font.BOLD, 24));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            add(header, BorderLayout.NORTH);

            JPanel content = new JPanel(new BorderLayout());
            content.setBackground(LIGHT_CONTENT_BG);
            
            JPanel statsPanel = createStatsCards();
            content.add(statsPanel, BorderLayout.NORTH);

            JPanel clubInfoPanel = new JPanel(new BorderLayout());
            clubInfoPanel.setBorder(BorderFactory.createTitledBorder("Club Information"));
            clubInfoPanel.setBackground(LIGHT_CONTENT_BG);
            
            lblClubName.setFont(new Font("SansSerif", Font.BOLD, 18));
            clubInfoPanel.add(lblClubName, BorderLayout.NORTH);

            taMission.setLineWrap(true);
            taMission.setWrapStyleWord(true);
            taMission.setEditable(false);
            taMission.setBorder(new EmptyBorder(10, 0, 10, 0));
            taMission.setFont(new Font("SansSerif", Font.PLAIN, 14));

            clubInfoPanel.add(new JScrollPane(taMission), BorderLayout.CENTER);

            JButton editBtn = new JButton("✏️ Edit Club Info");
            editBtn.setBackground(ACCENT_COLOR);
            editBtn.setForeground(Color.WHITE);
            editBtn.setFocusPainted(false);
            editBtn.addActionListener(e -> openEditClubDialog());
            clubInfoPanel.add(editBtn, BorderLayout.SOUTH);

            content.add(clubInfoPanel, BorderLayout.CENTER);
            add(content, BorderLayout.CENTER);
        }

        private JPanel createStatsCards() {
            JPanel statsPanel = new JPanel(new GridLayout(1, 4, 15, 15));
            statsPanel.setBackground(LIGHT_CONTENT_BG);
            statsPanel.setBorder(new EmptyBorder(0, 0, 20, 0));

            statsPanel.add(createStatCard("👥 Active Members", lblMemberCount, new Color(59, 130, 246)));
            statsPanel.add(createStatCard("📅 Upcoming Events", lblUpcomingEvents, new Color(16, 185, 129)));
            statsPanel.add(createStatCard("⏳ Pending Requests", lblPendingRequests, new Color(245, 158, 11)));
            statsPanel.add(createStatCard("💰 Budget Requests", lblBudgetRequests, new Color(139, 92, 246)));

            return statsPanel;
        }

        private JPanel createStatCard(String title, JLabel valueLabel, Color color) {
            JPanel card = new JPanel(new BorderLayout());
            card.setBackground(Color.WHITE);
            card.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(229, 231, 235), 1),
                new EmptyBorder(20, 15, 20, 15)
            ));
            
            JLabel titleLabel = new JLabel(title);
            titleLabel.setFont(new Font("SansSerif", Font.PLAIN, 14));
            titleLabel.setForeground(new Color(107, 114, 128));
            
            valueLabel.setFont(new Font("SansSerif", Font.BOLD, 32));
            valueLabel.setForeground(color);
            valueLabel.setHorizontalAlignment(SwingConstants.CENTER);
            
            card.add(titleLabel, BorderLayout.NORTH);
            card.add(valueLabel, BorderLayout.CENTER);
            
            return card;
        }

        public void loadOverview() {
            if (myClub != null) {
                lblClubName.setText(myClub.getName() + " • " + myClub.getCategory() + " • Status: " + myClub.getStatus());
                taMission.setText(myClub.getMission());
                loadStats();
            } else {
                lblClubName.setText("No club assigned");
                taMission.setText("Please contact admin to be assigned as a club leader.");
            }
        }

        private void loadStats() {
            SwingWorker<Void, Void> worker = new SwingWorker<>() {
                int memberCount = 0;
                int upcomingEvents = 0;
                int pendingRequests = 0;
                int budgetRequests = 0;
                
                @Override
                protected Void doInBackground() {
                    memberCount = MembershipDAO.countActiveMembers(myClub.getId());
                    
                    List<Event> events = EventDAO.getEventsByClub(myClub.getId());
                    LocalDateTime now = LocalDateTime.now();
                    for (Event event : events) {
                        if (event.getEventDate() != null && event.getEventDate().isAfter(now)) {
                            upcomingEvents++;
                        }
                    }
                    
                    List<User> pendingMembers = MembershipDAO.getPendingMembers(myClub.getId());
                    pendingRequests = pendingMembers.size();
                    
                    budgetRequests = countPendingBudgetRequests();
                    
                    return null;
                }

                @Override
                protected void done() {
                    lblMemberCount.setText(String.valueOf(memberCount));
                    lblUpcomingEvents.setText(String.valueOf(upcomingEvents));
                    lblPendingRequests.setText(String.valueOf(pendingRequests));
                    lblBudgetRequests.setText(String.valueOf(budgetRequests));
                }
            };
            worker.execute();
        }

        private int countPendingBudgetRequests() {
            List<String> budgets = BudgetDAO.getBudgetsByClub(myClub.getId());
            int count = 0;
            for (String budget : budgets) {
                if (budget.contains("PENDING")) {
                    count++;
                }
            }
            return count;
        }

        private void openEditClubDialog() {
            if (myClub == null) return;

            JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
            JTextField name = new JTextField(myClub.getName(), 20);
            JTextField category = new JTextField(myClub.getCategory(), 20);
            JTextArea mission = new JTextArea(myClub.getMission(), 4, 30);
            mission.setLineWrap(true);
            mission.setWrapStyleWord(true);

            form.add(new JLabel("Name:"));
            form.add(name);
            form.add(new JLabel("Category:"));
            form.add(category);
            form.add(new JLabel("Mission:"));
            form.add(new JScrollPane(mission));

            int ok = JOptionPane.showConfirmDialog(this, form, "Edit Club", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (ok != JOptionPane.OK_OPTION) return;

            myClub.setName(name.getText().trim());
            myClub.setCategory(category.getText().trim());
            myClub.setMission(mission.getText().trim());
            boolean updated = ClubDAO.updateClub(myClub);

            if (updated) {
                lblClubName.setText(myClub.getName() + " • " + myClub.getCategory() + " • Status: " + myClub.getStatus());
                taMission.setText(myClub.getMission());
                JOptionPane.showMessageDialog(this, "✅ Club updated successfully!");
            } else {
                JOptionPane.showMessageDialog(this, "❌ Failed to update club.");
            }
        }
    }

    private class MembersPanel extends JPanel {
        private DefaultTableModel membersModel;
        private DefaultTableModel pendingModel;
        private JTable membersTable;
        private JTable pendingTable;
        private JLabel pendingCountLabel;
        private JLabel activeCountLabel;

        public MembersPanel() {
            initializeUI();
        }

        private void initializeUI() {
            setLayout(new BorderLayout(10, 10));
            setBackground(LIGHT_CONTENT_BG);
            setBorder(new EmptyBorder(15, 15, 15, 15));

            // Header with improved styling
            JPanel headerPanel = new JPanel(new BorderLayout());
            headerPanel.setBackground(LIGHT_CONTENT_BG);
            
            JLabel header = new JLabel("👥 Member Management");
            header.setFont(new Font("SansSerif", Font.BOLD, 28));
            header.setForeground(new Color(31, 41, 55));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            headerPanel.add(header, BorderLayout.WEST);

            // Stats panel
            JPanel statsPanel = createStatsPanel();
            headerPanel.add(statsPanel, BorderLayout.EAST);
            add(headerPanel, BorderLayout.NORTH);

            // Main content with split pane
            JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
            splitPane.setDividerLocation(300);
            splitPane.setDividerSize(8);
            splitPane.setBorder(null);

            // Pending Requests Section
            JPanel pendingPanel = createPendingSection();
            splitPane.setTopComponent(pendingPanel);

            // Active Members Section
            JPanel membersPanel = createActiveMembersSection();
            splitPane.setBottomComponent(membersPanel);

            add(splitPane, BorderLayout.CENTER);
            
            // Load initial data
            loadMembers();
        }

        private JPanel createStatsPanel() {
            JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 0));
            statsPanel.setBackground(LIGHT_CONTENT_BG);
            
            pendingCountLabel = createStatBadge("⏳ Pending", "0", new Color(245, 158, 11));
            activeCountLabel = createStatBadge("✅ Active", "0", new Color(16, 185, 129));
            
            statsPanel.add(pendingCountLabel);
            statsPanel.add(activeCountLabel);
            
            return statsPanel;
        }

        private JLabel createStatBadge(String label, String value, Color color) {
            JPanel badgePanel = new JPanel(new BorderLayout(5, 0));
            badgePanel.setBackground(Color.WHITE);
            badgePanel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(229, 231, 235), 1),
                new EmptyBorder(8, 12, 8, 12)
            ));
            
            JLabel labelLbl = new JLabel(label);
            labelLbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
            labelLbl.setForeground(new Color(107, 114, 128));
            
            JLabel valueLbl = new JLabel(value);
            valueLbl.setFont(new Font("SansSerif", Font.BOLD, 16));
            valueLbl.setForeground(color);
            
            badgePanel.add(labelLbl, BorderLayout.NORTH);
            badgePanel.add(valueLbl, BorderLayout.CENTER);
            
            // Wrap in a label for easy adding to flow layout
            JLabel wrapper = new JLabel() {
                @Override
                public Dimension getPreferredSize() {
                    return badgePanel.getPreferredSize();
                }
            };
            wrapper.setLayout(new BorderLayout());
            wrapper.add(badgePanel);
            return wrapper;
        }

        private JPanel createPendingSection() {
            JPanel panel = new JPanel(new BorderLayout(10, 10));
            panel.setBackground(Color.WHITE);
            panel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(229, 231, 235), 1, true),
                new EmptyBorder(15, 15, 15, 15)
            ));

            // Header with title and count
            JPanel headerPanel = new JPanel(new BorderLayout());
            headerPanel.setBackground(Color.WHITE);
            
            JLabel titleLabel = new JLabel("📝 Pending Membership Requests");
            titleLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
            titleLabel.setForeground(new Color(55, 65, 81));
            
            JLabel countLabel = new JLabel("Awaiting your approval");
            countLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
            countLabel.setForeground(new Color(107, 114, 128));
            
            headerPanel.add(titleLabel, BorderLayout.WEST);
            headerPanel.add(countLabel, BorderLayout.EAST);
            panel.add(headerPanel, BorderLayout.NORTH);

            // Table for pending requests
            pendingModel = new DefaultTableModel(new Object[]{"ID", "Name", "Email", "Applied Date", "Status"}, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
                
                @Override
                public Class<?> getColumnClass(int columnIndex) {
                    return columnIndex == 4 ? JLabel.class : String.class;
                }
            };
            
            pendingTable = createStyledTable(pendingModel);
            pendingTable.setRowHeight(40);
            
            // Custom renderer for status column
            pendingTable.getColumnModel().getColumn(4).setCellRenderer(new StatusRenderer());
            
            JScrollPane scrollPane = new JScrollPane(pendingTable);
            scrollPane.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(229, 231, 235), 1),
                new EmptyBorder(10, 0, 0, 0)
            ));
            panel.add(scrollPane, BorderLayout.CENTER);

            // Action buttons
            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
            buttonPanel.setBackground(Color.WHITE);
            
            JButton approveBtn = createActionButton("✅ Approve All", new Color(16, 185, 129), "Approve all pending requests");
            JButton approveSelectedBtn = createActionButton("✅ Approve Selected", new Color(16, 185, 129), "Approve selected request");
            JButton rejectBtn = createActionButton("❌ Reject Selected", new Color(220, 38, 38), "Reject selected request");
            
            approveBtn.addActionListener(e -> approveAllPending());
            approveSelectedBtn.addActionListener(e -> handlePendingAction("ACTIVE"));
            rejectBtn.addActionListener(e -> handlePendingAction("REJECTED"));
            
            buttonPanel.add(approveBtn);
            buttonPanel.add(approveSelectedBtn);
            buttonPanel.add(rejectBtn);
            panel.add(buttonPanel, BorderLayout.SOUTH);

            return panel;
        }

        private JPanel createActiveMembersSection() {
            JPanel panel = new JPanel(new BorderLayout(10, 10));
            panel.setBackground(Color.WHITE);
            panel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(229, 231, 235), 1, true),
                new EmptyBorder(15, 15, 15, 15)
            ));

            // Header
            JPanel headerPanel = new JPanel(new BorderLayout());
            headerPanel.setBackground(Color.WHITE);
            
            JLabel titleLabel = new JLabel("👥 Active Members");
            titleLabel.setFont(new Font("SansSerif", Font.BOLD, 18));
            titleLabel.setForeground(new Color(55, 65, 81));
            
            JLabel countLabel = new JLabel("Club members with active status");
            countLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
            countLabel.setForeground(new Color(107, 114, 128));
            
            headerPanel.add(titleLabel, BorderLayout.WEST);
            headerPanel.add(countLabel, BorderLayout.EAST);
            panel.add(headerPanel, BorderLayout.NORTH);

            // Table for active members
            membersModel = new DefaultTableModel(new Object[]{"ID", "Name", "Email", "Join Date", "Status"}, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
                
                @Override
                public Class<?> getColumnClass(int columnIndex) {
                    return columnIndex == 4 ? JLabel.class : String.class;
                }
            };
            
            membersTable = createStyledTable(membersModel);
            membersTable.setRowHeight(40);
            
            // Custom renderer for status column
            membersTable.getColumnModel().getColumn(4).setCellRenderer(new StatusRenderer());
            
            JScrollPane scrollPane = new JScrollPane(membersTable);
            scrollPane.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(229, 231, 235), 1),
                new EmptyBorder(10, 0, 0, 0)
            ));
            panel.add(scrollPane, BorderLayout.CENTER);

            // Action buttons
            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
            buttonPanel.setBackground(Color.WHITE);
            
            JButton removeBtn = createActionButton("🗑️ Remove Member", new Color(220, 38, 38), "Remove selected member");
            JButton exportBtn = createActionButton("📊 Export List", new Color(59, 130, 246), "Export member list to CSV");
            JButton refreshBtn = createActionButton("🔄 Refresh", new Color(100, 100, 100), "Refresh member data");
            
            removeBtn.addActionListener(e -> removeSelectedMember());
            exportBtn.addActionListener(e -> exportMemberList());
            refreshBtn.addActionListener(e -> loadMembers());
            
            buttonPanel.add(removeBtn);
            buttonPanel.add(exportBtn);
            buttonPanel.add(refreshBtn);
            panel.add(buttonPanel, BorderLayout.SOUTH);

            return panel;
        }

        private JTable createStyledTable(DefaultTableModel model) {
            JTable table = new JTable(model);
            
            // Styling
            table.setFont(new Font("SansSerif", Font.PLAIN, 13));
            table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
            table.getTableHeader().setBackground(new Color(249, 250, 251));
            table.getTableHeader().setForeground(new Color(55, 65, 81));
            table.getTableHeader().setBorder(new LineBorder(new Color(229, 231, 235)));
            table.setShowGrid(true);
            table.setGridColor(new Color(229, 231, 235));
            table.setSelectionBackground(new Color(219, 234, 254));
            table.setSelectionForeground(Color.BLACK);
            table.setIntercellSpacing(new Dimension(0, 0));
            
            // Center align all columns except name/email
            DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
            centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
            for (int i = 0; i < table.getColumnCount(); i++) {
                if (i != 1 && i != 2) { // Don't center name and email columns
                    table.getColumnModel().getColumn(i).setCellRenderer(centerRenderer);
                }
            }
            
            return table;
        }

        private JButton createActionButton(String text, Color color, String tooltip) {
            JButton button = new JButton(text);
            button.setBackground(color);
            button.setForeground(Color.WHITE);
            button.setFocusPainted(false);
            button.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(color.darker(), 1),
                new EmptyBorder(8, 12, 8, 12)
            ));
            button.setFont(new Font("SansSerif", Font.BOLD, 12));
            button.setToolTipText(tooltip);
            
            // Hover effect
            button.addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) {
                    button.setBackground(color.brighter());
                }
                public void mouseExited(MouseEvent e) {
                    button.setBackground(color);
                }
            });
            
            return button;
        }

        public void loadMembers() {
            if (myClub == null) return;
            
            SwingWorker<Void, Void> worker = new SwingWorker<>() {
                List<User> members;
                List<User> pending;
                
                @Override
                protected Void doInBackground() {
                    members = MembershipDAO.getClubMembers(myClub.getId());
                    pending = MembershipDAO.getPendingMembers(myClub.getId());
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        // Clear existing data
                        membersModel.setRowCount(0);
                        pendingModel.setRowCount(0);
                        
                        // Load active members
                        for (User user : members) {
                            String joinDate = "2024-01-01"; // You might want to get actual join date from your data
                            membersModel.addRow(new Object[]{
                                user.getId(), 
                                user.getFullname(), 
                                user.getEmail(), 
                                joinDate,
                                createStatusLabel("ACTIVE", new Color(16, 185, 129))
                            });
                        }
                        
                        // Load pending requests
                        for (User user : pending) {
                            String appliedDate = "2024-01-01"; // You might want to get actual applied date
                            pendingModel.addRow(new Object[]{
                                user.getId(), 
                                user.getFullname(), 
                                user.getEmail(), 
                                appliedDate,
                                createStatusLabel("PENDING", new Color(245, 158, 11))
                            });
                        }
                        
                        // Update counters
                        pendingCountLabel.setText(String.valueOf(pending.size()));
                        activeCountLabel.setText(String.valueOf(members.size()));
                        
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(MembersPanel.this, 
                            "Failed to load members: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        }

        private JLabel createStatusLabel(String status, Color color) {
            JLabel statusLabel = new JLabel(status);
            statusLabel.setOpaque(true);
            statusLabel.setBackground(color);
            statusLabel.setForeground(Color.WHITE);
            statusLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
            statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
            statusLabel.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
            
            // Make it rounded (approximate)
            statusLabel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(color.darker(), 1, true),
                new EmptyBorder(2, 6, 2, 6)
            ));
            
            return statusLabel;
        }

        private void approveAllPending() {
            if (pendingModel.getRowCount() == 0) {
                JOptionPane.showMessageDialog(this, "No pending requests to approve.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            
            int confirm = JOptionPane.showConfirmDialog(this, 
                "Are you sure you want to approve ALL pending membership requests?\n\nThis will approve " + pendingModel.getRowCount() + " requests.",
                "Approve All Requests", JOptionPane.YES_NO_OPTION);
                
            if (confirm != JOptionPane.YES_OPTION) return;
            
            boolean allSuccess = true;
            for (int i = 0; i < pendingModel.getRowCount(); i++) {
                int userId = (int) pendingModel.getValueAt(i, 0);
                boolean success = MembershipDAO.updateStatus(myClub.getId(), userId, "ACTIVE");
                if (!success) {
                    allSuccess = false;
                }
            }
            
            if (allSuccess) {
                JOptionPane.showMessageDialog(this, "✅ All pending requests approved successfully!");
                loadMembers();
            } else {
                JOptionPane.showMessageDialog(this, "⚠️ Some requests may not have been approved. Please check and try again.");
            }
        }

        private void handlePendingAction(String targetStatus) {
            int row = pendingTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Please select a pending request.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            
            int userId = (int) pendingModel.getValueAt(row, 0);
            String userName = (String) pendingModel.getValueAt(row, 1);
            String action = targetStatus.equals("ACTIVE") ? "approve" : "reject";
            
            int confirm = JOptionPane.showConfirmDialog(this, 
                "Are you sure you want to " + action + " " + userName + "'s membership request?",
                "Confirm " + (targetStatus.equals("ACTIVE") ? "Approval" : "Rejection"), 
                JOptionPane.YES_NO_OPTION);
                
            if (confirm != JOptionPane.YES_OPTION) return;
            
            boolean ok = MembershipDAO.updateStatus(myClub.getId(), userId, targetStatus);
            if (ok) {
                JOptionPane.showMessageDialog(this, "✅ Member status updated successfully!");
                loadMembers();
            } else {
                JOptionPane.showMessageDialog(this, "❌ Failed to update member status.");
            }
        }

        private void removeSelectedMember() {
            int row = membersTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Please select a member to remove.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            
            int userId = (int) membersModel.getValueAt(row, 0);
            String userName = (String) membersModel.getValueAt(row, 1);
            
            int confirm = JOptionPane.showConfirmDialog(this, 
                "Are you sure you want to remove " + userName + " from the club?\n\nThis action cannot be undone.",
                "Confirm Member Removal", JOptionPane.YES_NO_OPTION);
                
            if (confirm != JOptionPane.YES_OPTION) return;
            
            boolean ok = MembershipDAO.removeMember(myClub.getId(), userId);
            if (ok) {
                JOptionPane.showMessageDialog(this, "✅ Member removed successfully!");
                loadMembers();
            } else {
                JOptionPane.showMessageDialog(this, "❌ Failed to remove member.");
            }
        }

        private void exportMemberList() {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Export Member List to CSV");
            fileChooser.setSelectedFile(new File("club_members.csv"));
            
            if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                File file = fileChooser.getSelectedFile();
                if (!file.getName().toLowerCase().endsWith(".csv")) {
                    file = new File(file.getAbsolutePath() + ".csv");
                }
                
                try (PrintWriter writer = new PrintWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
                    // Write header
                    writer.println("ID,Name,Email,Join Date,Status");
                    
                    // Write data
                    for (int i = 0; i < membersModel.getRowCount(); i++) {
                        String id = membersModel.getValueAt(i, 0).toString();
                        String name = escapeCsv(membersModel.getValueAt(i, 1).toString());
                        String email = escapeCsv(membersModel.getValueAt(i, 2).toString());
                        String joinDate = membersModel.getValueAt(i, 3).toString();
                        String status = "ACTIVE";
                        
                        writer.println(String.join(",", id, name, email, joinDate, status));
                    }
                    
                    JOptionPane.showMessageDialog(this, 
                        "Member list exported successfully to: " + file.getName(), 
                        "Export Complete", JOptionPane.INFORMATION_MESSAGE);
                        
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, 
                        "Failed to export CSV: " + ex.getMessage(), 
                        "Export Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }

        private String escapeCsv(String value) {
            if (value == null) return "";
            if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
                return "\"" + value.replace("\"", "\"\"") + "\"";
            }
            return value;
        }

        // Custom renderer for status cells
        private class StatusRenderer extends DefaultTableCellRenderer {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                if (value instanceof JLabel) {
                    JLabel statusLabel = (JLabel) value;
                    if (isSelected) {
                        statusLabel.setBackground(statusLabel.getBackground().darker());
                    }
                    return statusLabel;
                }
                return super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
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

            JLabel header = new JLabel("Event Management");
            header.setFont(new Font("SansSerif", Font.BOLD, 24));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            add(header, BorderLayout.NORTH);

            JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
            controlPanel.setBackground(LIGHT_CONTENT_BG);
            
            JButton addBtn = createActionButton("➕ Add Event", ACCENT_COLOR);
            JButton cancelBtn = createActionButton("❌ Cancel Event", new Color(220, 38, 38));
            JButton calendarBtn = createActionButton("📅 Calendar View", new Color(101, 163, 13));
            JButton refreshBtn = createActionButton("🔄 Refresh", new Color(100, 100, 100));

            addBtn.addActionListener(e -> openCreateEventDialog());
            cancelBtn.addActionListener(e -> cancelSelectedEvent());
            calendarBtn.addActionListener(e -> openCalendarDialog());
            refreshBtn.addActionListener(e -> loadEvents());

            controlPanel.add(addBtn);
            controlPanel.add(cancelBtn);
            controlPanel.add(calendarBtn);
            controlPanel.add(refreshBtn);
            
            add(controlPanel, BorderLayout.NORTH);

            eventsModel = new DefaultTableModel(
                new Object[]{"ID", "Title", "Date", "Venue", "Capacity", "Status"}, 0
            ) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            
            eventsTable = new JTable(eventsModel);
            eventsTable.setRowHeight(35);
            eventsTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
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
            button.setFont(new Font("SansSerif", Font.BOLD, 12));
            return button;
        }

        public void loadEvents() {
            if (myClub == null) return;
            
            SwingWorker<List<Event>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<Event> doInBackground() {
                    return EventDAO.getEventsByClub(myClub.getId());
                }

                @Override
                protected void done() {
                    try {
                        List<Event> events = get();
                        eventsModel.setRowCount(0);
                        for (Event event : events) {
                            String dateStr = event.getEventDate() != null ? 
                                event.getEventDate().format(DT_FMT) : "Not set";
                            eventsModel.addRow(new Object[]{
                                event.getId(),
                                event.getTitle(),
                                dateStr,
                                event.getVenue(),
                                event.getCapacity(),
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

        private void openCreateEventDialog() {
            JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Create New Event", true);
            dialog.setLayout(new BorderLayout());
            dialog.setSize(500, 400);
            dialog.setLocationRelativeTo(this);

            JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
            form.setBorder(new EmptyBorder(20, 20, 20, 20));

            JTextField titleField = new JTextField();
            JTextField dateField = new JTextField(LocalDateTime.now().plusDays(7).format(DT_FMT));
            JComboBox<Room> roomCombo = new JComboBox<>();
            JTextField capacityField = new JTextField("50");
            JCheckBox budgetCheck = new JCheckBox("Request Budget");

            for (Room room : RoomDAO.getAllRooms()) {
                roomCombo.addItem(room);
            }

            form.add(new JLabel("Event Title:"));
            form.add(titleField);
            form.add(new JLabel("Date & Time (yyyy-MM-dd HH:mm):"));
            form.add(dateField);
            form.add(new JLabel("Room:"));
            form.add(roomCombo);
            form.add(new JLabel("Capacity:"));
            form.add(capacityField);
            form.add(new JLabel("Budget Required:"));
            form.add(budgetCheck);

            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton createBtn = new JButton("Create Event");
            JButton cancelBtn = new JButton("Cancel");

            createBtn.setBackground(ACCENT_COLOR);
            createBtn.setForeground(Color.WHITE);
            createBtn.addActionListener(e -> {
                try {
                    Room selectedRoom = (Room) roomCombo.getSelectedItem();
                    LocalDateTime dateTime = LocalDateTime.parse(dateField.getText().trim(), DT_FMT);
                    int capacity = Integer.parseInt(capacityField.getText().trim());

                    Event event = new Event();
                    event.setClubId(myClub.getId());
                    event.setTitle(titleField.getText().trim());
                    event.setEventDate(dateTime);
                    event.setVenue(selectedRoom.getName());
                    event.setCapacity(capacity);
                    event.setBudgetRequested(budgetCheck.isSelected());
                    event.setBudgetStatus(budgetCheck.isSelected() ? "PENDING" : "NONE");
                    event.setRoomId(selectedRoom.getId());

                    boolean success = EventDAO.createEvent(event);
                    if (success) {
                        JOptionPane.showMessageDialog(dialog, "✅ Event created successfully!");
                        dialog.dispose();
                        loadEvents();
                    } else {
                        JOptionPane.showMessageDialog(dialog, "❌ Failed to create event.");
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(dialog, "Invalid input: " + ex.getMessage());
                }
            });

            cancelBtn.addActionListener(e -> dialog.dispose());
            
            buttonPanel.add(createBtn);
            buttonPanel.add(cancelBtn);

            dialog.add(form, BorderLayout.CENTER);
            dialog.add(buttonPanel, BorderLayout.SOUTH);
            dialog.setVisible(true);
        }

        private void cancelSelectedEvent() {
            int row = eventsTable.getSelectedRow();
            if (row == -1) {
                JOptionPane.showMessageDialog(this, "Please select an event to cancel.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            int eventId = (int) eventsModel.getValueAt(row, 0);
            String eventTitle = (String) eventsModel.getValueAt(row, 1);

            int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to cancel the event:\n\"" + eventTitle + "\"?",
                "Confirm Cancellation", JOptionPane.YES_NO_OPTION);

            if (confirm == JOptionPane.YES_OPTION) {
                boolean success = EventDAO.cancelEvent(eventId, true);
                if (success) {
                    JOptionPane.showMessageDialog(this, "✅ Event cancelled successfully!");
                    loadEvents();
                } else {
                    JOptionPane.showMessageDialog(this, "❌ Failed to cancel event.");
                }
            }
        }

        private void openCalendarDialog() {
            JDialog calendarDialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Event Calendar", true);
            calendarDialog.setLayout(new BorderLayout());
            calendarDialog.setSize(800, 600);
            calendarDialog.setLocationRelativeTo(this);

            JPanel calendarPanel = new JPanel(new BorderLayout());
            calendarPanel.setBorder(new EmptyBorder(10, 10, 10, 10));

            CalendarPanel calendar = new CalendarPanel();
            calendarPanel.add(calendar, BorderLayout.CENTER);

            JTextArea eventDetails = new JTextArea(10, 30);
            eventDetails.setEditable(false);
            eventDetails.setFont(new Font("SansSerif", Font.PLAIN, 12));
            eventDetails.setBorder(BorderFactory.createTitledBorder("Events for Selected Date"));
            
            calendar.addDateSelectionListener(selectedDate -> {
                loadEventsForDate(selectedDate, eventDetails);
            });

            JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, calendarPanel, new JScrollPane(eventDetails));
            splitPane.setDividerLocation(400);
            
            calendarDialog.add(splitPane, BorderLayout.CENTER);
            calendarDialog.setVisible(true);
        }

        private void loadEventsForDate(LocalDate date, JTextArea eventDetails) {
            if (myClub == null) return;
            
            SwingWorker<List<Event>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<Event> doInBackground() {
                    return EventDAO.getEventsByDateAndClub(date.toString(), myClub.getId());
                }

                @Override
                protected void done() {
                    try {
                        List<Event> events = get();
                        StringBuilder sb = new StringBuilder();
                        
                        if (events.isEmpty()) {
                            sb.append("No events scheduled for ").append(date).append("\n");
                        } else {
                            sb.append("Events for ").append(date).append(":\n\n");
                            for (Event event : events) {
                                sb.append("📅 ").append(event.getTitle()).append("\n");
                                sb.append("   Time: ").append(event.getEventDate().format(TIME_FMT)).append("\n");
                                sb.append("   Venue: ").append(event.getVenue()).append("\n");
                                sb.append("   Status: ").append(event.getBudgetStatus()).append("\n\n");
                            }
                        }
                        
                        eventDetails.setText(sb.toString());
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        eventDetails.setText("Error loading events: " + ex.getMessage());
                    }
                }
            };
            worker.execute();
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
            header.setFont(new Font("SansSerif", Font.BOLD, 24));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            add(header, BorderLayout.NORTH);

            JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
            controlPanel.setBackground(LIGHT_CONTENT_BG);
            
            JButton requestBtn = createActionButton("💰 Request Budget", ACCENT_COLOR);
            JButton refreshBtn = createActionButton("🔄 Refresh", new Color(100, 100, 100));

            requestBtn.addActionListener(e -> openBudgetRequestDialog());
            refreshBtn.addActionListener(e -> loadBudgets());

            controlPanel.add(requestBtn);
            controlPanel.add(refreshBtn);
            
            add(controlPanel, BorderLayout.NORTH);

            budgetsModel = new DefaultTableModel(new Object[]{"Event", "Amount", "Status", "Admin Feedback"}, 0) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            
            budgetsTable = new JTable(budgetsModel);
            budgetsTable.setRowHeight(35);
            budgetsTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
            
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
            button.setFont(new Font("SansSerif", Font.BOLD, 12));
            return button;
        }

        public void loadBudgets() {
            if (myClub == null) return;
            
            SwingWorker<List<String>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<String> doInBackground() {
                    return BudgetDAO.getBudgetsByClub(myClub.getId());
                }

                @Override
                protected void done() {
                    try {
                        List<String> budgets = get();
                        budgetsModel.setRowCount(0);
                        
                        for (String budget : budgets) {
                            String[] parts = budget.split(" \\| ");
                            if (parts.length >= 3) {
                                String adminFeedback = "";
                                if (parts.length > 3 && parts[2].equals("REJECTED")) {
                                    for (int i = 3; i < parts.length; i++) {
                                        if (parts[i].contains("Rejected Reason:")) {
                                            adminFeedback = parts[i].replace("❌ Rejected Reason: ", "");
                                            break;
                                        }
                                    }
                                }
                                
                                budgetsModel.addRow(new Object[]{
                                    parts[0],
                                    parts[1],
                                    parts[2],
                                    adminFeedback
                                });
                            }
                        }
                        
                        if (budgets.isEmpty()) {
                            budgetsModel.addRow(new Object[]{"No budget requests", "", "", ""});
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

        private void openBudgetRequestDialog() {
            List<Event> events = EventDAO.getEventsByClub(myClub.getId());
            if (events.isEmpty()) {
                JOptionPane.showMessageDialog(this, "No events available. Please create an event first.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Request Budget", true);
            dialog.setLayout(new BorderLayout());
            dialog.setSize(500, 400);
            dialog.setLocationRelativeTo(this);

            JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
            form.setBorder(new EmptyBorder(20, 20, 20, 20));

            JComboBox<String> eventCombo = new JComboBox<>();
            for (Event event : events) {
                eventCombo.addItem(event.getTitle() + " (ID: " + event.getId() + ")");
            }

            JTextField amountField = new JTextField();
            JTextArea reasonArea = new JTextArea(4, 30);
            reasonArea.setLineWrap(true);
            reasonArea.setWrapStyleWord(true);

            form.add(new JLabel("Select Event:"));
            form.add(eventCombo);
            form.add(new JLabel("Amount:"));
            form.add(amountField);
            form.add(new JLabel("Reason:"));
            form.add(new JScrollPane(reasonArea));

            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton requestBtn = new JButton("Submit Request");
            JButton cancelBtn = new JButton("Cancel");

            requestBtn.setBackground(ACCENT_COLOR);
            requestBtn.setForeground(Color.WHITE);
            requestBtn.addActionListener(e -> {
                try {
                    int selectedIndex = eventCombo.getSelectedIndex();
                    if (selectedIndex == -1) {
                        JOptionPane.showMessageDialog(dialog, "Please select an event.");
                        return;
                    }
                    
                    Event selectedEvent = events.get(selectedIndex);
                    double amount = Double.parseDouble(amountField.getText().trim());
                    String reason = reasonArea.getText().trim();

                    if (reason.isEmpty()) {
                        JOptionPane.showMessageDialog(dialog, "Please provide a reason for the budget request.");
                        return;
                    }

                    boolean success = BudgetDAO.requestBudget(myClub.getId(), selectedEvent.getId(), amount, reason);
                    if (success) {
                        JOptionPane.showMessageDialog(dialog, "✅ Budget request submitted successfully!");
                        dialog.dispose();
                        loadBudgets();
                    } else {
                        JOptionPane.showMessageDialog(dialog, "❌ Failed to submit budget request.");
                    }
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(dialog, "Please enter a valid amount.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(dialog, "Error: " + ex.getMessage());
                }
            });

            cancelBtn.addActionListener(e -> dialog.dispose());
            
            buttonPanel.add(requestBtn);
            buttonPanel.add(cancelBtn);

            dialog.add(form, BorderLayout.CENTER);
            dialog.add(buttonPanel, BorderLayout.SOUTH);
            dialog.setVisible(true);
        }
    }

    private class DiscussionPanel extends JPanel {
        private JPanel messagesPanel;
        private JTextField messageField;
        private Timer refreshTimer;
        private JScrollPane scrollPane;

        public DiscussionPanel() {
            initializeUI();
        }

        private void initializeUI() {
            setLayout(new BorderLayout(10, 10));
            setBackground(LIGHT_CONTENT_BG);
            setBorder(new EmptyBorder(10, 10, 10, 10));

            JLabel header = new JLabel("Discussion Board");
            header.setFont(new Font("SansSerif", Font.BOLD, 24));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            add(header, BorderLayout.NORTH);

            if (myClub == null) {
                JLabel noClubLabel = new JLabel("No club assigned. Please contact administrator.", SwingConstants.CENTER);
                noClubLabel.setFont(new Font("SansSerif", Font.ITALIC, 16));
                noClubLabel.setForeground(Color.GRAY);
                add(noClubLabel, BorderLayout.CENTER);
                return;
            }

            messagesPanel = new JPanel();
            messagesPanel.setLayout(new BoxLayout(messagesPanel, BoxLayout.Y_AXIS));
            messagesPanel.setBackground(new Color(240, 242, 245));
            
            scrollPane = new JScrollPane(messagesPanel);
            scrollPane.setBorder(null);
            scrollPane.getVerticalScrollBar().setUnitIncrement(16);
            scrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            add(scrollPane, BorderLayout.CENTER);

            JPanel inputPanel = new JPanel(new BorderLayout(10, 10));
            inputPanel.setBorder(new EmptyBorder(10, 0, 0, 0));
            inputPanel.setBackground(Color.WHITE);
            
            messageField = new JTextField();
            messageField.setFont(new Font("SansSerif", Font.PLAIN, 14));
            messageField.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(200, 200, 200), 1),
                new EmptyBorder(8, 12, 8, 12)
            ));
            
            JButton sendBtn = new JButton("Send");
            sendBtn.setBackground(new Color(0, 180, 0));
            sendBtn.setForeground(Color.WHITE);
            sendBtn.setFocusPainted(false);
            sendBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
            sendBtn.setBorder(new EmptyBorder(8, 16, 8, 16));
            
            sendBtn.addActionListener(e -> sendMessage());
            messageField.addActionListener(e -> sendMessage());

            inputPanel.add(messageField, BorderLayout.CENTER);
            inputPanel.add(sendBtn, BorderLayout.EAST);

            add(inputPanel, BorderLayout.SOUTH);

            refreshTimer = new Timer(3000, e -> refreshMessages());
            refreshTimer.start();
            
            refreshMessages();
        }

        public void refreshMessages() {
            if (myClub == null) return;
            
            SwingWorker<List<Discussion>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<Discussion> doInBackground() {
                    return DiscussionDAO.getDiscussionsByClub(myClub.getId());
                }

                @Override
                protected void done() {
                    try {
                        List<Discussion> discussions = get();
                        messagesPanel.removeAll();
                        
                        for (Discussion discussion : discussions) {
                            boolean isMyMessage = discussion.getUserId() == leader.getId();
                            JPanel messageBubble = createMessageBubble(discussion, isMyMessage);
                            messagesPanel.add(messageBubble);
                            messagesPanel.add(Box.createRigidArea(new Dimension(0, 5)));
                        }
                        
                        messagesPanel.add(Box.createVerticalGlue());
                        
                        SwingUtilities.invokeLater(() -> {
                            messagesPanel.revalidate();
                            messagesPanel.repaint();
                            JScrollBar vertical = scrollPane.getVerticalScrollBar();
                            vertical.setValue(vertical.getMaximum());
                        });
                        
                    } catch (Exception ex) {
                        ex.printStackTrace();
                    }
                }
            };
            worker.execute();
        }

        private JPanel createMessageBubble(Discussion discussion, boolean isMyMessage) {
            JPanel bubblePanel = new JPanel(new BorderLayout());
            bubblePanel.setOpaque(false);
            
            JPanel messagePanel = new JPanel(new BorderLayout());
            messagePanel.setBackground(isMyMessage ? new Color(220, 248, 198) : Color.WHITE);
            messagePanel.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(200, 200, 200), 1, true),
                new EmptyBorder(8, 12, 8, 12)
            ));
            messagePanel.setMaximumSize(new Dimension(400, Integer.MAX_VALUE));
            
            JTextArea messageText = new JTextArea(discussion.getMessage());
            messageText.setEditable(false);
            messageText.setLineWrap(true);
            messageText.setWrapStyleWord(true);
            messageText.setBackground(isMyMessage ? new Color(220, 248, 198) : Color.WHITE);
            messageText.setFont(new Font("SansSerif", Font.PLAIN, 14));
            
            String timeStr = discussion.getCreatedAt() != null ? 
                discussion.getCreatedAt().toLocalDateTime().format(DateTimeFormatter.ofPattern("HH:mm")) : "Unknown";
            JLabel timeLabel = new JLabel(timeStr);
            timeLabel.setFont(new Font("SansSerif", Font.PLAIN, 10));
            timeLabel.setForeground(Color.GRAY);
            
            if (!isMyMessage) {
                JLabel senderLabel = new JLabel(discussion.getUserName());
                senderLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
                senderLabel.setForeground(new Color(59, 130, 246));
                messagePanel.add(senderLabel, BorderLayout.NORTH);
            }
            
            messagePanel.add(messageText, BorderLayout.CENTER);
            messagePanel.add(timeLabel, BorderLayout.SOUTH);
            
            if (isMyMessage) {
                bubblePanel.add(messagePanel, BorderLayout.EAST);
            } else {
                bubblePanel.add(messagePanel, BorderLayout.WEST);
            }
            
            return bubblePanel;
        }

        private void sendMessage() {
            String message = messageField.getText().trim();
            if (message.isEmpty()) {
                return;
            }

            boolean success = DiscussionDAO.addMessage(myClub.getId(), leader.getId(), message);
            if (success) {
                messageField.setText("");
                refreshMessages();
            } else {
                JOptionPane.showMessageDialog(this, "❌ Failed to send message.", "Error", JOptionPane.ERROR_MESSAGE);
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

    private class NotificationsPanel extends JPanel {
        private JTextArea notificationsArea;
        private JTextField notificationField;

        public NotificationsPanel() {
            initializeUI();
        }

        private void initializeUI() {
            setLayout(new BorderLayout(10, 10));
            setBackground(LIGHT_CONTENT_BG);
            setBorder(new EmptyBorder(10, 10, 10, 10));

            JLabel header = new JLabel("Notifications");
            header.setFont(new Font("SansSerif", Font.BOLD, 24));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            add(header, BorderLayout.NORTH);

            if (myClub == null) {
                JLabel noClubLabel = new JLabel("No club assigned. Cannot send notifications.", SwingConstants.CENTER);
                noClubLabel.setFont(new Font("SansSerif", Font.ITALIC, 16));
                noClubLabel.setForeground(Color.GRAY);
                add(noClubLabel, BorderLayout.CENTER);
                return;
            }

            JPanel sendPanel = new JPanel(new BorderLayout(10, 10));
            sendPanel.setBorder(BorderFactory.createTitledBorder("Send Notification to Club Members"));
            
            notificationField = new JTextField();
            JButton sendBtn = createActionButton("📤 Send Notification", ACCENT_COLOR);
            
            sendBtn.addActionListener(e -> sendNotification());
            notificationField.addActionListener(e -> sendNotification());

            sendPanel.add(new JLabel("Message:"), BorderLayout.NORTH);
            sendPanel.add(notificationField, BorderLayout.CENTER);
            sendPanel.add(sendBtn, BorderLayout.EAST);
            
            add(sendPanel, BorderLayout.NORTH);

            notificationsArea = new JTextArea(15, 50);
            notificationsArea.setEditable(false);
            notificationsArea.setFont(new Font("SansSerif", Font.PLAIN, 12));
            notificationsArea.setLineWrap(true);
            notificationsArea.setWrapStyleWord(true);
            
            JScrollPane scrollPane = new JScrollPane(notificationsArea);
            scrollPane.setBorder(BorderFactory.createTitledBorder("Recent Notifications"));
            scrollPane.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(200, 200, 200), 1, true),
                new EmptyBorder(5, 5, 5, 5)
            ));
            
            add(scrollPane, BorderLayout.CENTER);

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
            button.setFont(new Font("SansSerif", Font.BOLD, 12));
            return button;
        }

        public void loadNotifications() {
            if (myClub == null) return;
            
            SwingWorker<List<Notification>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<Notification> doInBackground() {
                    return NotificationDAO.getNotificationsByClub(myClub.getId());
                }

                @Override
                protected void done() {
                    try {
                        List<Notification> notifications = get();
                        StringBuilder sb = new StringBuilder();
                        
                        for (Notification notification : notifications) {
                            String timestamp = notification.getCreatedAt() != null ? 
                                notification.getCreatedAt().toString().substring(0, 16) : "Unknown";
                            sb.append("[").append(timestamp).append("]\n")
                              .append(notification.getMessage()).append("\n")
                              .append("―".repeat(50)).append("\n\n");
                        }
                        
                        if (notifications.isEmpty()) {
                            sb.append("No notifications yet.");
                        }
                        
                        notificationsArea.setText(sb.toString());
                        notificationsArea.setCaretPosition(0);
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        notificationsArea.setText("Failed to load notifications: " + ex.getMessage());
                    }
                }
            };
            worker.execute();
        }

        private void sendNotification() {
            String message = notificationField.getText().trim();
            if (message.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter a message.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            boolean success = NotificationDAO.sendNotification(myClub.getId(), message);
            if (success) {
                notificationField.setText("");
                JOptionPane.showMessageDialog(this, "✅ Notification sent successfully!");
                loadNotifications();
            } else {
                JOptionPane.showMessageDialog(this, "❌ Failed to send notification.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private class ReportsPanel extends JPanel {
        private DefaultTableModel reportsModel;
        private JTable reportsTable;
        private JPanel totalApprovedPanel;
        private JPanel totalSpentPanel;
        private JPanel totalVariancePanel;
        private JPanel overallStatusPanel;
        
        private final Color POSITIVE_GREEN = new Color(34, 197, 94);
        private final Color NEGATIVE_RED = new Color(239, 68, 68);
        private final Color WARNING_ORANGE = new Color(245, 158, 11);

        public ReportsPanel() {
            initializeUI();
        }

        private void initializeUI() {
            setLayout(new BorderLayout(10, 10));
            setBackground(LIGHT_CONTENT_BG);
            setBorder(new EmptyBorder(10, 10, 10, 10));

            JLabel header = new JLabel("Financial Reports");
            header.setFont(new Font("SansSerif", Font.BOLD, 24));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            add(header, BorderLayout.NORTH);

            if (myClub == null) {
                JLabel noClubLabel = new JLabel("No club assigned. Cannot generate reports.", SwingConstants.CENTER);
                noClubLabel.setFont(new Font("SansSerif", Font.ITALIC, 16));
                noClubLabel.setForeground(Color.GRAY);
                add(noClubLabel, BorderLayout.CENTER);
                return;
            }

            JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
            controlPanel.setBackground(LIGHT_CONTENT_BG);
            
            JButton refreshBtn = createActionButton("🔄 Refresh Reports", ACCENT_COLOR);
            JButton recordSpentBtn = createActionButton("💵 Record Actual Spent", new Color(101, 163, 13));
            JButton exportCsvBtn = createActionButton("📊 Export to CSV", new Color(139, 92, 246));
            JButton exportPdfBtn = createActionButton("📄 Export to PDF", new Color(220, 38, 38));

            refreshBtn.addActionListener(e -> loadReports());
            recordSpentBtn.addActionListener(e -> openRecordSpentDialog());
            exportCsvBtn.addActionListener(e -> exportToCSV());
            exportPdfBtn.addActionListener(e -> exportToPDF());

            controlPanel.add(refreshBtn);
            controlPanel.add(recordSpentBtn);
            controlPanel.add(exportCsvBtn);
            controlPanel.add(exportPdfBtn);
            
            add(controlPanel, BorderLayout.NORTH);

            reportsModel = new DefaultTableModel(
                new Object[]{"Event", "Approved Budget", "Actual Spent", "Variance", "Status"}, 0
            ) {
                @Override
                public boolean isCellEditable(int row, int column) {
                    return false;
                }
            };
            
            reportsTable = new JTable(reportsModel);
            reportsTable.setRowHeight(35);
            reportsTable.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12));
            
            reportsTable.getColumnModel().getColumn(3).setCellRenderer(new VarianceRenderer());
            reportsTable.getColumnModel().getColumn(4).setCellRenderer(new StatusRenderer());
            
            JScrollPane scrollPane = new JScrollPane(reportsTable);
            scrollPane.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(200, 200, 200), 1, true),
                new EmptyBorder(5, 5, 5, 5)
            ));
            add(scrollPane, BorderLayout.CENTER);

            JPanel summaryPanel = createSummaryPanel();
            add(summaryPanel, BorderLayout.SOUTH);
            
            loadReports();
        }

        private JPanel createSummaryPanel() {
            JPanel summaryPanel = new JPanel(new GridLayout(1, 4, 10, 10));
            summaryPanel.setBorder(BorderFactory.createTitledBorder("Financial Summary"));
            summaryPanel.setBackground(Color.WHITE);
            summaryPanel.setPreferredSize(new Dimension(getWidth(), 80));

            totalApprovedPanel = createSummaryLabel("Total Approved Budget", "R 0.00", ACCENT_COLOR);
            totalSpentPanel = createSummaryLabel("Total Actual Spent", "R 0.00", new Color(59, 130, 246));
            totalVariancePanel = createSummaryLabel("Total Variance", "R 0.00", POSITIVE_GREEN);
            overallStatusPanel = createSummaryLabel("Overall Status", "On Budget", POSITIVE_GREEN);

            summaryPanel.add(totalApprovedPanel);
            summaryPanel.add(totalSpentPanel);
            summaryPanel.add(totalVariancePanel);
            summaryPanel.add(overallStatusPanel);

            return summaryPanel;
        }

        private JPanel createSummaryLabel(String title, String value, Color color) {
            JPanel panel = new JPanel(new BorderLayout());
            panel.setBackground(Color.WHITE);
            panel.setBorder(new EmptyBorder(10, 10, 10, 10));

            JLabel titleLabel = new JLabel(title);
            titleLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
            titleLabel.setForeground(Color.GRAY);

            JLabel valueLabel = new JLabel(value);
            valueLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
            valueLabel.setForeground(color);

            panel.add(titleLabel, BorderLayout.NORTH);
            panel.add(valueLabel, BorderLayout.CENTER);

            return panel;
        }

        private JButton createActionButton(String text, Color color) {
            JButton button = new JButton(text);
            button.setBackground(color);
            button.setForeground(Color.WHITE);
            button.setFocusPainted(false);
            button.setBorder(new EmptyBorder(8, 12, 8, 12));
            button.setFont(new Font("SansSerif", Font.BOLD, 12));
            return button;
        }

        public void loadReports() {
            if (myClub == null) return;
            
            SwingWorker<List<Event>, Void> worker = new SwingWorker<>() {
                @Override
                protected List<Event> doInBackground() {
                    return getApprovedBudgetEvents();
                }

                @Override
                protected void done() {
                    try {
                        List<Event> events = get();
                        reportsModel.setRowCount(0);
                        
                        double totalApproved = 0;
                        double totalSpent = 0;
                        double totalVariance = 0;
                        
                        for (Event event : events) {
                            double approved = event.getApprovedBudget();
                            double spent = event.getActualSpent();
                            double variance = approved - spent;
                            
                            String status = getBudgetStatus(variance);
                            
                            reportsModel.addRow(new Object[]{
                                event.getTitle(),
                                String.format("R %.2f", approved),
                                String.format("R %.2f", spent),
                                String.format("R %.2f", variance),
                                status
                            });
                            
                            totalApproved += approved;
                            totalSpent += spent;
                            totalVariance += variance;
                        }
                        
                        updateSummaryLabels(totalApproved, totalSpent, totalVariance);
                        
                        System.out.println("✅ Reports loaded successfully: " + events.size() + " events");
                        
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        JOptionPane.showMessageDialog(ReportsPanel.this, 
                            "Failed to load reports: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            };
            worker.execute();
        }

        private List<Event> getApprovedBudgetEvents() {
            if (myClub == null) return new ArrayList<>();
            
            List<Event> approvedEvents = EventDAO.getApprovedBudgetEvents(myClub.getId());
            System.out.println("📊 Loaded " + approvedEvents.size() + " approved budget events for reports");
            return approvedEvents;
        }

        private double getActualSpentForEvent(String eventTitle) {
            if (myClub == null) return 0.0;
            return EventDAO.getActualSpentByEventTitle(eventTitle, myClub.getId());
        }

        private void updateSummaryLabels(double totalApproved, double totalSpent, double totalVariance) {
            JLabel approvedValueLabel = (JLabel) totalApprovedPanel.getComponent(1);
            approvedValueLabel.setText(String.format("R %.2f", totalApproved));
            approvedValueLabel.setForeground(ACCENT_COLOR);
            
            JLabel spentValueLabel = (JLabel) totalSpentPanel.getComponent(1);
            spentValueLabel.setText(String.format("R %.2f", totalSpent));
            spentValueLabel.setForeground(new Color(59, 130, 246));
            
            JLabel varianceValueLabel = (JLabel) totalVariancePanel.getComponent(1);
            Color varianceColor = totalVariance >= 0 ? POSITIVE_GREEN : NEGATIVE_RED;
            varianceValueLabel.setForeground(varianceColor);
            varianceValueLabel.setText(String.format("R %.2f", totalVariance));
            
            JLabel statusValueLabel = (JLabel) overallStatusPanel.getComponent(1);
            String overallStatus = totalVariance >= 0 ? "✅ Under Budget" : "❌ Over Budget";
            Color statusColor = totalVariance >= 0 ? POSITIVE_GREEN : NEGATIVE_RED;
            statusValueLabel.setForeground(statusColor);
            statusValueLabel.setText(overallStatus);
        }

        private String getBudgetStatus(double variance) {
            if (variance > 0) {
                return "✅ Under Budget";
            } else if (variance < 0) {
                return "❌ Over Budget";
            } else {
                return "⚪ On Budget";
            }
        }

        private void openRecordSpentDialog() {
            List<Event> events = getApprovedBudgetEvents();
            if (events.isEmpty()) {
                JOptionPane.showMessageDialog(this, 
                    "No approved budget events available.", 
                    "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }

            JDialog dialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Record Actual Spent", true);
            dialog.setLayout(new BorderLayout());
            dialog.setSize(450, 300);
            dialog.setLocationRelativeTo(this);

            JPanel form = new JPanel(new GridLayout(0, 2, 10, 10));
            form.setBorder(new EmptyBorder(20, 20, 20, 20));

            JComboBox<Event> eventCombo = new JComboBox<>();
            for (Event event : events) {
                eventCombo.addItem(event);
            }

            JTextField spentField = new JTextField();

            eventCombo.addActionListener(e -> {
                Event selected = (Event) eventCombo.getSelectedItem();
                if (selected != null) {
                    spentField.setText(String.format("%.2f", selected.getApprovedBudget()));
                }
            });

            if (eventCombo.getItemCount() > 0) {
                Event firstEvent = eventCombo.getItemAt(0);
                spentField.setText(String.format("%.2f", firstEvent.getApprovedBudget()));
            }

            form.add(new JLabel("Select Event:"));
            form.add(eventCombo);
            form.add(new JLabel("Approved Budget:"));
            JLabel approvedLabel = new JLabel("R 0.00");
            approvedLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
            approvedLabel.setForeground(ACCENT_COLOR);
            form.add(approvedLabel);
            form.add(new JLabel("Actual Amount Spent:"));
            form.add(spentField);

            eventCombo.addActionListener(e -> {
                Event selected = (Event) eventCombo.getSelectedItem();
                if (selected != null) {
                    approvedLabel.setText(String.format("R %.2f", selected.getApprovedBudget()));
                }
            });

            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton saveBtn = new JButton("Save");
            JButton cancelBtn = new JButton("Cancel");

            saveBtn.setBackground(ACCENT_COLOR);
            saveBtn.setForeground(Color.WHITE);
            saveBtn.addActionListener(e -> {
                try {
                    Event selectedEvent = (Event) eventCombo.getSelectedItem();
                    if (selectedEvent == null) {
                        JOptionPane.showMessageDialog(dialog, "Please select an event.");
                        return;
                    }
                    
                    double spent = Double.parseDouble(spentField.getText().trim());

                    boolean success = updateActualSpent(selectedEvent.getTitle(), spent);
                    
                    if (success) {
                        JOptionPane.showMessageDialog(dialog, "✅ Actual spent recorded successfully!");
                        dialog.dispose();
                        loadReports();
                    } else {
                        JOptionPane.showMessageDialog(dialog, "❌ Failed to record actual spent. Event may not exist.");
                    }
                } catch (NumberFormatException ex) {
                    JOptionPane.showMessageDialog(dialog, "Please enter a valid amount.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(dialog, "Error: " + ex.getMessage());
                }
            });

            cancelBtn.addActionListener(e -> dialog.dispose());
            
            buttonPanel.add(saveBtn);
            buttonPanel.add(cancelBtn);

            dialog.add(form, BorderLayout.CENTER);
            dialog.add(buttonPanel, BorderLayout.SOUTH);
            dialog.setVisible(true);
        }

        private boolean updateActualSpent(String eventTitle, double spent) {
            if (myClub == null) return false;
            
            if (!EventDAO.eventExists(eventTitle, myClub.getId())) {
                System.err.println("❌ Event '" + eventTitle + "' not found for club " + myClub.getId());
                return false;
            }
            
            boolean success = EventDAO.updateActualSpent(eventTitle, myClub.getId(), spent);
            if (success) {
                System.out.println("✅ Successfully updated actual spent for '" + eventTitle + "': R " + spent);
            } else {
                System.err.println("❌ Failed to update actual spent for '" + eventTitle + "'");
            }
            return success;
        }

        private void exportToCSV() {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Export Financial Reports to CSV");
            fileChooser.setSelectedFile(new File("financial_reports.csv"));
            
            if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                File file = fileChooser.getSelectedFile();
                if (!file.getName().toLowerCase().endsWith(".csv")) {
                    file = new File(file.getAbsolutePath() + ".csv");
                }
                
                try {
                    generateCSVReport(file);
                    JOptionPane.showMessageDialog(this, 
                        "CSV report exported successfully to: " + file.getName(), 
                        "Export Complete", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, 
                        "Failed to export CSV: " + ex.getMessage(), 
                        "Export Error", JOptionPane.ERROR_MESSAGE);
                    ex.printStackTrace();
                }
            }
        }

        private void generateCSVReport(File file) throws IOException {
            try (PrintWriter writer = new PrintWriter(new FileWriter(file, StandardCharsets.UTF_8))) {
                writer.println("Event,Approved Budget,Actual Spent,Variance,Status");
                
                for (int i = 0; i < reportsModel.getRowCount(); i++) {
                    String event = escapeCsv((String) reportsModel.getValueAt(i, 0));
                    String approved = escapeCsv((String) reportsModel.getValueAt(i, 1));
                    String spent = escapeCsv((String) reportsModel.getValueAt(i, 2));
                    String variance = escapeCsv((String) reportsModel.getValueAt(i, 3));
                    String status = escapeCsv((String) reportsModel.getValueAt(i, 4));
                    
                    writer.println(String.join(",", event, approved, spent, variance, status));
                }
                
                writer.println();
                writer.println("# FINANCIAL SUMMARY");
                JLabel approvedLabel = (JLabel) totalApprovedPanel.getComponent(1);
                JLabel spentLabel = (JLabel) totalSpentPanel.getComponent(1);
                JLabel varianceLabel = (JLabel) totalVariancePanel.getComponent(1);
                JLabel statusLabel = (JLabel) overallStatusPanel.getComponent(1);
                
                writer.println("# Total Approved Budget: " + approvedLabel.getText());
                writer.println("# Total Actual Spent: " + spentLabel.getText());
                writer.println("# Total Variance: " + varianceLabel.getText());
                writer.println("# Overall Status: " + statusLabel.getText());
                writer.println("# Generated: " + new java.util.Date());
                writer.println("# Club: " + (myClub != null ? myClub.getName() : "Unknown Club"));
            }
        }

        private String escapeCsv(String value) {
            if (value == null) return "";
            if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
                return "\"" + value.replace("\"", "\"\"") + "\"";
            }
            return value;
        }

        private void exportToPDF() {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Export Financial Reports to PDF");
            fileChooser.setSelectedFile(new File("financial_reports.pdf"));
            
            if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                File file = fileChooser.getSelectedFile();
                if (!file.getName().toLowerCase().endsWith(".pdf")) {
                    file = new File(file.getAbsolutePath() + ".pdf");
                }
                
                try {
                    generatePDFReport(file);
                    JOptionPane.showMessageDialog(this, 
                        "PDF report exported successfully to: " + file.getName(), 
                        "Export Complete", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, 
                        "Failed to export PDF: " + ex.getMessage(), 
                        "Export Error", JOptionPane.ERROR_MESSAGE);
                    ex.printStackTrace();
                }
            }
        }

        private void generatePDFReport(File file) throws Exception {
            com.itextpdf.text.Document document = new com.itextpdf.text.Document();
            com.itextpdf.text.pdf.PdfWriter.getInstance(document, new FileOutputStream(file));
            document.open();
            
            com.itextpdf.text.Font titleFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 18, com.itextpdf.text.Font.BOLD);
            com.itextpdf.text.Paragraph title = new com.itextpdf.text.Paragraph("CLUBCONNECT FINANCIAL REPORT", titleFont);
            title.setAlignment(com.itextpdf.text.Element.ALIGN_CENTER);
            title.setSpacingAfter(20);
            document.add(title);
            
            com.itextpdf.text.Font infoFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 10);
            com.itextpdf.text.Paragraph clubInfo = new com.itextpdf.text.Paragraph();
            clubInfo.add(new com.itextpdf.text.Chunk("Club: " + (myClub != null ? myClub.getName() : "Unknown Club") + "\n", infoFont));
            clubInfo.add(new com.itextpdf.text.Chunk("Report Generated: " + new java.util.Date(), infoFont));
            clubInfo.setSpacingAfter(15);
            document.add(clubInfo);
            
            com.itextpdf.text.Font sectionFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 14, com.itextpdf.text.Font.BOLD);
            com.itextpdf.text.Paragraph summaryTitle = new com.itextpdf.text.Paragraph("FINANCIAL SUMMARY", sectionFont);
            summaryTitle.setSpacingAfter(10);
            document.add(summaryTitle);
            
            JLabel approvedLabel = (JLabel) totalApprovedPanel.getComponent(1);
            JLabel spentLabel = (JLabel) totalSpentPanel.getComponent(1);
            JLabel varianceLabel = (JLabel) totalVariancePanel.getComponent(1);
            JLabel statusLabel = (JLabel) overallStatusPanel.getComponent(1);
            
            com.itextpdf.text.pdf.PdfPTable summaryTable = new com.itextpdf.text.pdf.PdfPTable(2);
            summaryTable.setWidthPercentage(100);
            
            addSummaryRow(summaryTable, "Total Approved Budget", approvedLabel.getText());
            addSummaryRow(summaryTable, "Total Actual Spent", spentLabel.getText());
            addSummaryRow(summaryTable, "Total Variance", varianceLabel.getText());
            addSummaryRow(summaryTable, "Overall Status", statusLabel.getText());
            
            document.add(summaryTable);
            document.add(new com.itextpdf.text.Paragraph(" "));
            
            com.itextpdf.text.Paragraph eventsTitle = new com.itextpdf.text.Paragraph("EVENT DETAILS", sectionFont);
            eventsTitle.setSpacingAfter(10);
            document.add(eventsTitle);
            
            com.itextpdf.text.pdf.PdfPTable eventsTable = new com.itextpdf.text.pdf.PdfPTable(5);
            eventsTable.setWidthPercentage(100);
            
            String[] headers = {"Event", "Approved Budget", "Actual Spent", "Variance", "Status"};
            com.itextpdf.text.Font headerFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 10, com.itextpdf.text.Font.BOLD);
            for (String header : headers) {
                com.itextpdf.text.pdf.PdfPCell headerCell = new com.itextpdf.text.pdf.PdfPCell(new com.itextpdf.text.Phrase(header, headerFont));
                headerCell.setBackgroundColor(com.itextpdf.text.BaseColor.LIGHT_GRAY);
                headerCell.setPadding(5);
                eventsTable.addCell(headerCell);
            }
            
            com.itextpdf.text.Font dataFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 9);
            for (int i = 0; i < reportsModel.getRowCount(); i++) {
                for (int j = 0; j < reportsModel.getColumnCount(); j++) {
                    String value = (String) reportsModel.getValueAt(i, j);
                    com.itextpdf.text.pdf.PdfPCell cell = new com.itextpdf.text.pdf.PdfPCell(new com.itextpdf.text.Phrase(value != null ? value : "", dataFont));
                    cell.setPadding(5);
                    eventsTable.addCell(cell);
                }
            }
            
            document.add(eventsTable);
            
            document.add(new com.itextpdf.text.Paragraph(" "));
            com.itextpdf.text.Font footerFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 8, com.itextpdf.text.Font.ITALIC);
            com.itextpdf.text.Paragraph footer = new com.itextpdf.text.Paragraph("End of Report - Generated by ClubConnect System", footerFont);
            footer.setAlignment(com.itextpdf.text.Element.ALIGN_CENTER);
            document.add(footer);
            
            document.close();
        }
        
        private void addSummaryRow(com.itextpdf.text.pdf.PdfPTable table, String label, String value) {
            com.itextpdf.text.Font labelFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 10, com.itextpdf.text.Font.BOLD);
            com.itextpdf.text.Font valueFont = new com.itextpdf.text.Font(com.itextpdf.text.Font.FontFamily.HELVETICA, 10);
            
            com.itextpdf.text.pdf.PdfPCell labelCell = new com.itextpdf.text.pdf.PdfPCell(new com.itextpdf.text.Phrase(label, labelFont));
            labelCell.setPadding(5);
            table.addCell(labelCell);
            
            com.itextpdf.text.pdf.PdfPCell valueCell = new com.itextpdf.text.pdf.PdfPCell(new com.itextpdf.text.Phrase(value, valueFont));
            valueCell.setPadding(5);
            table.addCell(valueCell);
        }

        private class VarianceRenderer extends DefaultTableCellRenderer {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                
                if (value instanceof String) {
                    String strValue = (String) value;
                    if (strValue.startsWith("R")) {
                        try {
                            double variance = Double.parseDouble(strValue.substring(2).trim());
                            if (variance > 0) {
                                c.setForeground(POSITIVE_GREEN);
                                setText("+" + strValue);
                            } else if (variance < 0) {
                                c.setForeground(NEGATIVE_RED);
                            } else {
                                c.setForeground(Color.GRAY);
                            }
                        } catch (NumberFormatException e) {
                            c.setForeground(Color.BLACK);
                        }
                    }
                }
                
                setHorizontalAlignment(SwingConstants.RIGHT);
                return c;
            }
        }

        private class StatusRenderer extends DefaultTableCellRenderer {
            @Override
            public Component getTableCellRendererComponent(JTable table, Object value,
                    boolean isSelected, boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
                
                if (value instanceof String) {
                    String status = (String) value;
                    if (status.contains("Under Budget")) {
                        c.setForeground(POSITIVE_GREEN);
                    } else if (status.contains("Over Budget")) {
                        c.setForeground(NEGATIVE_RED);
                    } else {
                        c.setForeground(Color.GRAY);
                    }
                }
                
                setHorizontalAlignment(SwingConstants.CENTER);
                return c;
            }
        }
    }

    private class MyClubsPanel extends JPanel {
        private JTextArea clubInfoArea;

        public MyClubsPanel() {
            initializeUI();
        }

        private void initializeUI() {
            setLayout(new BorderLayout(10, 10));
            setBackground(LIGHT_CONTENT_BG);
            setBorder(new EmptyBorder(10, 10, 10, 10));

            JLabel header = new JLabel("My Club Information");
            header.setFont(new Font("SansSerif", Font.BOLD, 24));
            header.setBorder(new EmptyBorder(0, 0, 20, 0));
            add(header, BorderLayout.NORTH);

            clubInfoArea = new JTextArea(15, 50);
            clubInfoArea.setEditable(false);
            clubInfoArea.setFont(new Font("SansSerif", Font.PLAIN, 14));
            clubInfoArea.setLineWrap(true);
            clubInfoArea.setWrapStyleWord(true);
            clubInfoArea.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(new Color(200, 200, 200), 1, true),
                new EmptyBorder(15, 15, 15, 15)
            ));
            
            JScrollPane scrollPane = new JScrollPane(clubInfoArea);
            add(scrollPane, BorderLayout.CENTER);

            JPanel refreshPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton refreshBtn = createActionButton("🔄 Refresh Info", ACCENT_COLOR);
            refreshBtn.addActionListener(e -> loadClubInfo());
            refreshPanel.add(refreshBtn);
            add(refreshPanel, BorderLayout.SOUTH);
            
            loadClubInfo();
        }

        private JButton createActionButton(String text, Color color) {
            JButton button = new JButton(text);
            button.setBackground(color);
            button.setForeground(Color.WHITE);
            button.setFocusPainted(false);
            button.setBorder(new EmptyBorder(8, 12, 8, 12));
            button.setFont(new Font("SansSerif", Font.BOLD, 12));
            return button;
        }

        public void loadClubInfo() {
            if (myClub == null) {
                clubInfoArea.setText("No club assigned to you.\n\nPlease contact the administrator to be assigned as a club leader.");
                return;
            }

            SwingWorker<Void, Void> worker = new SwingWorker<>() {
                @Override
                protected Void doInBackground() {
                    myClub = ClubDAO.getClubByLeaderId(leader.getId());
                    return null;
                }

                @Override
                protected void done() {
                    try {
                        if (myClub != null) {
                            StringBuilder sb = new StringBuilder();
                            sb.append("🏢 ").append(myClub.getName()).append("\n\n");
                            sb.append("📋 Category: ").append(myClub.getCategory()).append("\n\n");
                            sb.append("🎯 Status: ").append(myClub.getStatus()).append("\n\n");
                            sb.append("📝 Mission:\n").append(myClub.getMission()).append("\n\n");
                            
                            int memberCount = MembershipDAO.countActiveMembers(myClub.getId());
                            sb.append("👥 Active Members: ").append(memberCount).append("\n\n");
                            
                            List<Event> events = EventDAO.getEventsByClub(myClub.getId());
                            sb.append("📅 Total Events: ").append(events.size()).append("\n\n");
                            
                            List<User> pending = MembershipDAO.getPendingMembers(myClub.getId());
                            sb.append("⏳ Pending Membership Requests: ").append(pending.size()).append("\n\n");
                            
                            clubInfoArea.setText(sb.toString());
                        } else {
                            clubInfoArea.setText("Unable to load club information.\n\nYour club may have been deleted or your leadership role revoked.");
                        }
                    } catch (Exception ex) {
                        ex.printStackTrace();
                        clubInfoArea.setText("Error loading club information: " + ex.getMessage());
                    }
                }
            };
            worker.execute();
        }
    }

    private class CalendarPanel extends JPanel {
        private JLabel monthLabel;
        private JPanel calendarGrid;
        private LocalDate currentDate;
        private List<DateSelectionListener> listeners = new ArrayList<>();

        public CalendarPanel() {
            this.currentDate = LocalDate.now();
            initializeUI();
        }

        private void initializeUI() {
            setLayout(new BorderLayout());
            setBackground(Color.WHITE);
            setBorder(new EmptyBorder(10, 10, 10, 10));

            JPanel navigationPanel = new JPanel(new BorderLayout());
            navigationPanel.setBackground(Color.WHITE);
            
            JButton prevBtn = new JButton("◀");
            JButton nextBtn = new JButton("▶");
            monthLabel = new JLabel("", SwingConstants.CENTER);
            monthLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
            
            prevBtn.addActionListener(e -> navigateMonth(-1));
            nextBtn.addActionListener(e -> navigateMonth(1));
            
            navigationPanel.add(prevBtn, BorderLayout.WEST);
            navigationPanel.add(monthLabel, BorderLayout.CENTER);
            navigationPanel.add(nextBtn, BorderLayout.EAST);
            
            add(navigationPanel, BorderLayout.NORTH);

            calendarGrid = new JPanel(new GridLayout(0, 7, 2, 2));
            calendarGrid.setBackground(Color.WHITE);
            
            add(calendarGrid, BorderLayout.CENTER);
            
            updateCalendar();
        }

        private void navigateMonth(int direction) {
            currentDate = currentDate.plusMonths(direction);
            updateCalendar();
        }

        private void updateCalendar() {
            calendarGrid.removeAll();
            
            monthLabel.setText(currentDate.format(DateTimeFormatter.ofPattern("MMMM yyyy")));
            
            String[] days = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
            for (String day : days) {
                JLabel dayLabel = new JLabel(day, SwingConstants.CENTER);
                dayLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
                dayLabel.setForeground(Color.GRAY);
                calendarGrid.add(dayLabel);
            }
            
            LocalDate firstDay = currentDate.withDayOfMonth(1);
            int dayOfWeek = firstDay.getDayOfWeek().getValue() % 7;
            
            for (int i = 0; i < dayOfWeek; i++) {
                calendarGrid.add(new JLabel(""));
            }
            
            int daysInMonth = currentDate.lengthOfMonth();
            for (int day = 1; day <= daysInMonth; day++) {
                JButton dayButton = new JButton(String.valueOf(day));
                dayButton.setFont(new Font("SansSerif", Font.PLAIN, 12));
                dayButton.setFocusPainted(false);
                
                LocalDate buttonDate = LocalDate.of(currentDate.getYear(), currentDate.getMonth(), day);
                
                if (buttonDate.equals(LocalDate.now())) {
                    dayButton.setBackground(new Color(59, 130, 246));
                    dayButton.setForeground(Color.WHITE);
                }
                
                dayButton.addActionListener(e -> {
                    for (DateSelectionListener listener : listeners) {
                        listener.onDateSelected(buttonDate);
                    }
                });
                
                calendarGrid.add(dayButton);
            }
            
            calendarGrid.revalidate();
            calendarGrid.repaint();
        }

        public void addDateSelectionListener(DateSelectionListener listener) {
            listeners.add(listener);
        }

        public interface DateSelectionListener {
            void onDateSelected(LocalDate date);
        }
    }

    private class LeaderNavButtonListener implements ActionListener {
        private final String buttonText;
        
        public LeaderNavButtonListener(String text) {
            this.buttonText = text;
        }
        
        @Override
        public void actionPerformed(ActionEvent e) {
            switch (buttonText) {
                case "📊 Overview":
                    contentLayout.show(contentPanel, "OVERVIEW");
                    overviewPanel.loadOverview();
                    break;
                case "👥 Members":
                    contentLayout.show(contentPanel, "MEMBERS");
                    membersPanel.loadMembers();
                    break;
                case "📅 Events & Calendar":
                    contentLayout.show(contentPanel, "EVENTS");
                    eventsPanel.loadEvents();
                    break;
                case "💰 Budget Management":
                    contentLayout.show(contentPanel, "BUDGETS");
                    budgetsPanel.loadBudgets();
                    break;
                case "💬 Discussion Board":
                    contentLayout.show(contentPanel, "DISCUSSION");
                    discussionPanel.refreshMessages();
                    break;
                case "🔔 Notifications":
                    contentLayout.show(contentPanel, "NOTIFICATIONS");
                    notificationsPanel.loadNotifications();
                    break;
                case "📈 Financial Reports":
                    contentLayout.show(contentPanel, "REPORTS");
                    reportsPanel.loadReports();
                    break;
                case "🏢 My Club Info":
                    contentLayout.show(contentPanel, "MYCLUBS");
                    myClubsPanel.loadClubInfo();
                    break;
            }
        }
    }
}