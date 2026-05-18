package clubconnect.ui;

import clubconnect.dao.ClubDAO;
import clubconnect.dao.UserDAO;
import clubconnect.model.Club;
import clubconnect.model.User;
import clubconnect.db.DBManager;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.util.List;

public class LoginFrame extends JFrame {

    // Declare input fields as class members
    private JTextField emailField;
    private JPasswordField passwordField;
    private JLabel statusLabel;
    private JPanel clubsPanel;
    private CardLayout cardLayout;
    private JPanel rightCardPanel;

    // Declare confirmPasswordField as class member for registration
    private JPasswordField confirmPasswordField;

    // Medium gray color palette
    private final Color MEDIUM_GRAY = new Color(200, 200, 200);
    private final Color DARK_GRAY = new Color(100, 100, 100);
    private final Color LIGHT_GRAY = new Color(240, 240, 240);
    private final Color CARD_WHITE = new Color(250, 250, 250);

    public LoginFrame() {
        setTitle("ClubConnect — Your Campus Hub");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(980, 620);
        setLocationRelativeTo(null);
        setMinimumSize(new Dimension(900, 560));
        initUI();
    }

    private void initUI() {
        // Root panel with medium gray background
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MEDIUM_GRAY);
        root.setBorder(new EmptyBorder(16, 16, 16, 16));
        setContentPane(root);

        // Top bar with logo and "Sign Up" button
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        JLabel logo = new JLabel("ClubConnect");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 22));
        logo.setForeground(Color.WHITE);
        logo.setBorder(new EmptyBorder(6, 8, 6, 6));
        topBar.add(logo, BorderLayout.WEST);

        JButton signUpBtn = new JButton("Sign Up");
        styleGrayButton(signUpBtn);
        signUpBtn.setPreferredSize(new Dimension(100, 40));
        signUpBtn.addActionListener(e -> showCard("REGISTER"));
        JPanel rightTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        rightTop.setOpaque(false);
        rightTop.add(signUpBtn);
        topBar.add(rightTop, BorderLayout.EAST);

        root.add(topBar, BorderLayout.NORTH);

        // Split pane for Discover + Login/Register
        JSplitPane split = new JSplitPane();
        split.setResizeWeight(0.55);
        split.setDividerSize(6);
        split.setBorder(null);

        // Left panel (Featured clubs)
        JPanel left = createLeftPanel();
        split.setLeftComponent(left);

        // Right panel with CardLayout (Login, Register, Reset)
        cardLayout = new CardLayout();
        rightCardPanel = new JPanel(cardLayout);
        rightCardPanel.setOpaque(false);
        rightCardPanel.add(createLoginPanel(), "LOGIN");
        rightCardPanel.add(createRegisterPanel(), "REGISTER");
        rightCardPanel.add(createResetPanel(), "RESET");
        split.setRightComponent(rightCardPanel);

        root.add(split, BorderLayout.CENTER);

        // Footer
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER));
        footer.setOpaque(false);
        JLabel foot = new JLabel("© 2025 ClubConnect  •  Privacy  •  Contact");
        foot.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        foot.setForeground(Color.WHITE);
        foot.setBorder(new EmptyBorder(8, 0, 0, 0));
        footer.add(foot);
        root.add(footer, BorderLayout.SOUTH);

        loadGuestClubs();
    }

    private JPanel createLeftPanel() {
        JPanel left = new JPanel(new BorderLayout());
        left.setBackground(LIGHT_GRAY);
        left.setBorder(new EmptyBorder(24, 24, 24, 24));

        // Updated title and subtitle
        JLabel title = new JLabel("<html><b>Featured Campus Clubs</b></html>");
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));
        title.setForeground(DARK_GRAY);
        JLabel subtitle = new JLabel("<html>Explore student organizations and find your community</html>");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        subtitle.setForeground(new Color(100, 100, 100));

        JPanel titleBox = new JPanel();
        titleBox.setOpaque(false);
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.add(title);
        titleBox.add(Box.createVerticalStrut(6));
        titleBox.add(subtitle);

        left.add(titleBox, BorderLayout.NORTH);

        clubsPanel = new JPanel(new GridLayout(3, 1, 10, 10));
        clubsPanel.setOpaque(false);
        clubsPanel.setBorder(new EmptyBorder(16, 0, 0, 0));
        left.add(clubsPanel, BorderLayout.CENTER);

        JButton viewMore = new JButton("View More Clubs");
        styleGrayButton(viewMore);
        viewMore.addActionListener(e -> openClubsList());
        left.add(viewMore, BorderLayout.SOUTH);

        return left;
    }

    private JPanel createLoginPanel() {
        JPanel loginPanel = new JPanel(new GridBagLayout());
        loginPanel.setOpaque(false);

        JPanel card = new JPanel(new BorderLayout(8, 8));
        card.setBackground(CARD_WHITE);
        card.setBorder(new CompoundBorder(
                new LineBorder(DARK_GRAY),
                new EmptyBorder(24, 24, 24, 24)
        ));
        card.setPreferredSize(new Dimension(400, 420));

        JPanel loginForm = new JPanel();
        loginForm.setOpaque(false);
        loginForm.setLayout(new BoxLayout(loginForm, BoxLayout.Y_AXIS));
        loginForm.setBorder(new EmptyBorder(8, 8, 8, 8));

        // Initialize email & password fields with larger size
        emailField = new JTextField();
        passwordField = new JPasswordField();
        styleTextField(emailField, "Email");
        styleTextField(passwordField, "Password");

        JButton loginBtn = new JButton("Login");
        styleGrayButton(loginBtn);
        loginBtn.setPreferredSize(new Dimension(350, 45));
        loginBtn.addActionListener(e -> attemptLogin());

        JButton forgot = new JButton("Forgot password?");
        styleFlatButton(forgot);
        forgot.setBorder(null);
        forgot.setContentAreaFilled(false);
        forgot.setForeground(DARK_GRAY);
        forgot.addActionListener(e -> showCard("RESET"));

        statusLabel = new JLabel(" ");
        statusLabel.setForeground(new Color(217, 83, 79));
        statusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        // Layout form
        loginForm.add(createLabeledField("Email", emailField));
        loginForm.add(Box.createVerticalStrut(20));
        loginForm.add(createLabeledField("Password", passwordField));
        loginForm.add(Box.createVerticalStrut(25));
        
        // Center the login button
        JPanel buttonContainer = new JPanel(new FlowLayout(FlowLayout.CENTER));
        buttonContainer.setOpaque(false);
        buttonContainer.add(loginBtn);
        
        loginForm.add(buttonContainer);
        loginForm.add(Box.createVerticalStrut(15));
        
        // Only Forgot password (removed Back to Login from here)
        JPanel linkPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 0));
        linkPanel.setOpaque(false);
        linkPanel.add(forgot);
        
        loginForm.add(linkPanel);
        loginForm.add(Box.createVerticalStrut(10));
        loginForm.add(statusLabel);
        loginForm.add(Box.createVerticalGlue());

        card.add(loginForm, BorderLayout.CENTER);
        loginPanel.add(card);
        return loginPanel;
    }

    private JPanel createRegisterPanel() {
        JPanel registerPanel = new JPanel(new GridBagLayout());
        registerPanel.setOpaque(false);

        JPanel card = new JPanel(new BorderLayout(8, 8));
        card.setBackground(CARD_WHITE);
        card.setBorder(new CompoundBorder(
                new LineBorder(DARK_GRAY),
                new EmptyBorder(24, 24, 24, 24)
        ));
        card.setPreferredSize(new Dimension(500, 440));

        JPanel regForm = new JPanel();
        regForm.setOpaque(false);
        regForm.setLayout(new BoxLayout(regForm, BoxLayout.Y_AXIS));

        confirmPasswordField = new JPasswordField();

        JTextField studentIdField = new JTextField();
        JTextField fullnameField = new JTextField();
        JTextField regEmailField = new JTextField();
        JPasswordField regPasswordField = new JPasswordField();

        JLabel regStatusLabel = new JLabel(" ");

        styleTextField(studentIdField, "Student ID");
        styleTextField(fullnameField, "Full Name");
        styleTextField(regEmailField, "Email");
        styleTextField(regPasswordField, "Password");
        styleTextField(confirmPasswordField, "Confirm Password");

        regStatusLabel.setForeground(new Color(217, 83, 79));
        regStatusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        regForm.add(createLabeledField("Student ID", studentIdField));
        regForm.add(Box.createVerticalStrut(15));
        regForm.add(createLabeledField("Full Name", fullnameField));
        regForm.add(Box.createVerticalStrut(15));
        regForm.add(createLabeledField("Email", regEmailField));
        regForm.add(Box.createVerticalStrut(15));
        regForm.add(createLabeledField("Password", regPasswordField));
        regForm.add(Box.createVerticalStrut(15));
        regForm.add(createLabeledField("Confirm Password", confirmPasswordField));
        regForm.add(Box.createVerticalStrut(25));

        JButton registerBtn = new JButton("Sign Up");
        styleGrayButton(registerBtn);
        registerBtn.setPreferredSize(new Dimension(160, 45));

        registerBtn.addActionListener(e -> {
            // Registration logic
            String studentId = studentIdField.getText().trim();
            String fullname = fullnameField.getText().trim();
            String email = regEmailField.getText().trim();
            String password = new String(regPasswordField.getPassword()).trim();
            String confirmPassword = new String(confirmPasswordField.getPassword()).trim();

            if (fullname.isEmpty() || email.isEmpty() || password.isEmpty()) {
                regStatusLabel.setText("Full name, email, and password are required.");
                return;
            }
            if (!password.equals(confirmPassword)) {
                regStatusLabel.setText("Passwords do not match.");
                return;
            }
            if (!email.contains("@")) {
                regStatusLabel.setText("Invalid email format.");
                return;
            }

            String verificationCode = String.valueOf((int)(Math.random() * 900000) + 100000);
            boolean emailSent = UserDAO.sendVerificationCode(email, verificationCode);
            if (emailSent) {
                JOptionPane.showMessageDialog(this, "Verification code sent! Check your email.");
            } else {
                JOptionPane.showMessageDialog(this, "Failed to send email, using code: " + verificationCode);
            }

            String inputCode = JOptionPane.showInputDialog(this, "Enter verification code:");
            if (inputCode == null || !inputCode.equals(verificationCode)) {
                JOptionPane.showMessageDialog(this, "Verification failed. Registration cancelled.");
                return;
            }

            boolean success = UserDAO.createUser(studentId, fullname, email, password, "MEMBER");
            if (success) {
                JOptionPane.showMessageDialog(this, "Registration successful! Please log in.");
                showCard("LOGIN");
                studentIdField.setText("");
                fullnameField.setText("");
                regEmailField.setText("");
                regPasswordField.setText("");
                confirmPasswordField.setText("");
                regStatusLabel.setText("");
            } else {
                regStatusLabel.setText("Email or Student ID already exists.");
            }
        });

        JButton backBtn = new JButton("Back to Login");
        styleFlatButton(backBtn);
        backBtn.setPreferredSize(new Dimension(150, 45));
        backBtn.addActionListener(e -> showCard("LOGIN"));

        // Main buttons side by side
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        btnPanel.setOpaque(false);
        btnPanel.add(registerBtn);
        btnPanel.add(backBtn);

        regForm.add(btnPanel);
        regForm.add(Box.createVerticalStrut(15));
        regForm.add(regStatusLabel);

        card.add(regForm, BorderLayout.CENTER);
        registerPanel.add(card);
        return registerPanel;
    }

    private JPanel createResetPanel() {
        JPanel resetPanel = new JPanel(new GridBagLayout());
        resetPanel.setOpaque(false);

        JPanel card = new JPanel(new BorderLayout(8, 8));
        card.setBackground(CARD_WHITE);
        card.setBorder(new CompoundBorder(
                new LineBorder(DARK_GRAY),
                new EmptyBorder(24, 24, 24, 24)
        ));
        card.setPreferredSize(new Dimension(400, 450));

        JPanel resetForm = new JPanel();
        resetForm.setOpaque(false);
        resetForm.setLayout(new BoxLayout(resetForm, BoxLayout.Y_AXIS));

        JTextField resetEmailField = new JTextField();
        JTextField codeField = new JTextField();
        JPasswordField newPasswordField = new JPasswordField();
        JPasswordField confirmNewPasswordField = new JPasswordField();
        JLabel resetStatusLabel = new JLabel(" ");

        styleTextField(resetEmailField, "Email");
        styleTextField(codeField, "Reset Code");
        styleTextField(newPasswordField, "New Password");
        styleTextField(confirmNewPasswordField, "Confirm Password");

        resetStatusLabel.setForeground(new Color(217, 83, 79));
        resetStatusLabel.setFont(new Font("Segoe UI", Font.PLAIN, 12));

        resetForm.add(createLabeledField("Email", resetEmailField));
        resetForm.add(Box.createVerticalStrut(15));
        
        JButton sendCodeBtn = new JButton("Send Reset Code");
        styleGrayButton(sendCodeBtn);
        sendCodeBtn.setPreferredSize(new Dimension(350, 40));
        
        sendCodeBtn.addActionListener(e -> {
            String email = resetEmailField.getText().trim();
            if (email.isEmpty()) {
                resetStatusLabel.setText("Enter your email first.");
                return;
            }
            String result = UserDAO.generateResetCode(email);
            if (result != null && result.contains("Email sent successfully")) {
                JOptionPane.showMessageDialog(this, "Reset code sent! Check your email.");
                resetStatusLabel.setText("Reset code sent.");
            } else {
                JOptionPane.showMessageDialog(this, result != null ? result : "Failed to send reset code");
                resetStatusLabel.setText("Failed to send reset code.");
            }
        });
        
        JPanel sendCodeContainer = new JPanel(new FlowLayout(FlowLayout.CENTER));
        sendCodeContainer.setOpaque(false);
        sendCodeContainer.add(sendCodeBtn);
        resetForm.add(sendCodeContainer);
        
        resetForm.add(Box.createVerticalStrut(20));
        resetForm.add(createLabeledField("Reset Code", codeField));
        resetForm.add(Box.createVerticalStrut(20));
        resetForm.add(createLabeledField("New Password", newPasswordField));
        resetForm.add(Box.createVerticalStrut(20));
        resetForm.add(createLabeledField("Confirm Password", confirmNewPasswordField));
        resetForm.add(Box.createVerticalStrut(25));

        JButton resetBtn = new JButton("Reset Password");
        styleGrayButton(resetBtn);
        resetBtn.setPreferredSize(new Dimension(160, 45));

        resetBtn.addActionListener(e -> {
            String email = resetEmailField.getText().trim();
            String code = codeField.getText().trim();
            String newPass = new String(newPasswordField.getPassword());
            String confirmPass = new String(confirmNewPasswordField.getPassword());

            if (email.isEmpty() || code.isEmpty() || newPass.isEmpty()) {
                resetStatusLabel.setText("All fields are required.");
                return;
            }

            if (!UserDAO.verifyResetCode(email, code)) {
                resetStatusLabel.setText("Invalid or expired reset code.");
                return;
            }

            if (!newPass.equals(confirmPass)) {
                resetStatusLabel.setText("Passwords do not match.");
                return;
            }

            boolean success = UserDAO.resetPassword(email, newPass);
            if (success) {
                JOptionPane.showMessageDialog(this, "Password successfully reset! You can now log in.");
                showCard("LOGIN");
                resetEmailField.setText("");
                codeField.setText("");
                newPasswordField.setText("");
                confirmNewPasswordField.setText("");
                resetStatusLabel.setText("");
            } else {
                resetStatusLabel.setText("Password reset failed.");
            }
        });

        JButton backBtn = new JButton("Back to Login");
        styleFlatButton(backBtn);
        backBtn.setPreferredSize(new Dimension(150, 45));
        backBtn.addActionListener(e -> showCard("LOGIN"));

        // Main buttons side by side
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 20, 10));
        btnPanel.setOpaque(false);
        btnPanel.add(resetBtn);
        btnPanel.add(backBtn);

        resetForm.add(btnPanel);
        resetForm.add(Box.createVerticalStrut(15));
        resetForm.add(resetStatusLabel);

        card.add(resetForm, BorderLayout.CENTER);
        resetPanel.add(card);
        return resetPanel;
    }

    private void showCard(String cardName) {
        cardLayout.show(rightCardPanel, cardName);
    }

    private JPanel createLabeledField(String labelText, JTextField field) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);
        panel.setMaximumSize(new Dimension(350, 65));
        JLabel label = new JLabel(labelText);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        label.setForeground(DARK_GRAY);
        panel.add(label, BorderLayout.NORTH);
        styleTextField(field, labelText);
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    private void styleTextField(JTextField field, String placeholder) {
        field.setPreferredSize(new Dimension(350, 45));
        field.setMaximumSize(new Dimension(350, 45));
        field.setBorder(new RoundedBorder(8));
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBackground(Color.WHITE);
        setPlaceholder(field, placeholder);
    }

    private void styleTextField(JPasswordField field, String placeholder) {
        field.setPreferredSize(new Dimension(350, 45));
        field.setMaximumSize(new Dimension(350, 45));
        field.setBorder(new RoundedBorder(8));
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setBackground(Color.WHITE);
    }

    private void setPlaceholder(JTextField field, String placeholder) {
        field.setText(placeholder);
        field.setForeground(Color.GRAY);
        field.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                if (field.getText().equals(placeholder)) {
                    field.setText("");
                    field.setForeground(DARK_GRAY);
                }
            }
            public void focusLost(FocusEvent e) {
                if (field.getText().isEmpty()) {
                    field.setText(placeholder);
                    field.setForeground(Color.GRAY);
                }
            }
        });
    }

    private void styleGrayButton(JButton btn) {
        btn.setFocusPainted(false);
        btn.setBackground(DARK_GRAY);
        btn.setForeground(Color.WHITE);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        btn.setBorder(new RoundedBorder(8));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        
        // Add hover effects
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(new Color(80, 80, 80));
            }
            public void mouseExited(MouseEvent e) {
                btn.setBackground(DARK_GRAY);
            }
        });
    }

    private void styleFlatButton(JButton btn) {
        btn.setFocusPainted(false);
        btn.setBackground(CARD_WHITE);
        btn.setForeground(DARK_GRAY);
        btn.setBorder(new RoundedBorder(6));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        
        // Add hover effects for flat buttons
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) {
                btn.setBackground(LIGHT_GRAY);
            }
            public void mouseExited(MouseEvent e) {
                btn.setBackground(CARD_WHITE);
            }
        });
    }

    class RoundedBorder extends AbstractBorder {
        private int radius;
        public RoundedBorder(int radius) {
            this.radius = radius;
        }
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            g.setColor(DARK_GRAY);
            g.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
        }
        public Insets getBorderInsets(Component c) {
            return new Insets(4, 4, 4, 4);
        }
    }

    // ... (rest of the methods remain unchanged: loadGuestClubs, createClubCard, safeStr, openClubDetails, openClubsList, launch, attemptLogin)

    private void loadGuestClubs() {
        clubsPanel.removeAll();
        SwingWorker<List<Club>, Void> w = new SwingWorker<>() {
            @Override
            protected List<Club> doInBackground() {
                return ClubDAO.getClubs("Active");
            }

            @Override
            protected void done() {
                try {
                    List<Club> list = get();
                    if (list == null || list.isEmpty()) {
                        clubsPanel.add(new JLabel("<html><i>No active clubs available.</i></html>"));
                    } else {
                        int max = Math.min(3, list.size());
                        for (int i = 0; i < max; i++) {
                            clubsPanel.add(createClubCard(list.get(i)));
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
                clubsPanel.revalidate();
                clubsPanel.repaint();
            }
        };
        w.execute();
    }

    private JPanel createClubCard(Club c) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(CARD_WHITE);
        card.setBorder(new CompoundBorder(
                new LineBorder(DARK_GRAY),
                new EmptyBorder(10, 12, 10, 12)
        ));
        JLabel name = new JLabel("<html><b>" + safeStr(c.getName()) + "</b></html>");
        name.setForeground(DARK_GRAY);
        JLabel cat = new JLabel("<html><small>" + safeStr(c.getCategory()) + "</small></html>");
        cat.setForeground(new Color(90, 90, 90));

        JTextArea mission = new JTextArea(safeStr(c.getMission()));
        mission.setEditable(false);
        mission.setWrapStyleWord(true);
        mission.setLineWrap(true);
        mission.setOpaque(false);
        mission.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        mission.setForeground(new Color(80, 80, 80));

        JButton more = new JButton("View");
        styleGrayButton(more);
        more.addActionListener(e -> openClubDetails(c));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(name, BorderLayout.WEST);
        top.add(cat, BorderLayout.EAST);

        card.add(top, BorderLayout.NORTH);
        card.add(mission, BorderLayout.CENTER);
        card.add(more, BorderLayout.SOUTH);
        return card;
    }

    private String safeStr(String s) {
        return s == null ? "" : s;
    }

    private void openClubDetails(Club c) {
        String text = "<html><b>" + safeStr(c.getName()) + "</b><br/>"
                + "Category: " + safeStr(c.getCategory()) + "<br/><br/>"
                + safeStr(c.getMission()) + "</html>";
        JOptionPane.showMessageDialog(this, text, "Club Info", JOptionPane.INFORMATION_MESSAGE);
    }

    private void openClubsList() {
        JOptionPane.showMessageDialog(this, "Please log in to view all clubs.", "All Clubs", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void launch() {
        DBManager.initDatabase();

        String senderEmail = "relebohile.mopa@bothouniversity.com";
        String appPassword = "mwqx lqhz yyod xuzd"; // Gmail App Password

        UserDAO.initializeGmailService(senderEmail, appPassword);

        try {
            Class<?> flat = Class.forName("com.formdev.flatlaf.FlatLightLaf");
            flat.getMethod("setup").invoke(null);
        } catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
    }

    private void attemptLogin() {
        String email = emailField.getText().trim();
        String password = new String(passwordField.getPassword());
        if (email.isEmpty() || password.isEmpty()) {
            statusLabel.setText("Please enter email and password.");
            return;
        }

        statusLabel.setText("Authenticating...");
        SwingWorker<User, Void> w = new SwingWorker<>() {
            @Override
            protected User doInBackground() {
                return UserDAO.login(email, password);
            }

            @Override
            protected void done() {
                try {
                    User u = get();
                    if (u != null) {
                        dispose();
                        new MainFrame(u).setVisible(true);
                    } else {
                        statusLabel.setText("Invalid credentials.");
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    statusLabel.setText("Login failed (error).");
                }
            }
        };
        w.execute();
    }
}