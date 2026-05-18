package clubconnect.ui;

import clubconnect.model.User;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;

/**
 * MainFrame - Displays the appropriate dashboard depending on the user role.
 * Styled with the modern ClubConnect UI look.
 */
public class MainFrame extends JFrame {
    private final User user;
    private final JPanel contentPanel;

    public MainFrame(User user) {
        this.user = user;

        // --- Window setup ---
        setTitle("ClubConnect - " + user.getRole() + " Dashboard");
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(900, 600));
        getContentPane().setBackground(new Color(245, 246, 248));
        setLayout(new BorderLayout(0, 0));

        // --- Header (Top Navigation Bar) ---
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(120, 120, 120)); // Changed to gray
        header.setBorder(new EmptyBorder(14, 20, 14, 20));

        // Changed title to "ClubConnect System" in white
        JLabel titleLabel = new JLabel("ClubConnect System");
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setFont(new Font("Segoe UI", Font.BOLD, 20));

        JButton logoutBtn = new JButton("Logout");
        styleLogoutButton(logoutBtn);
        logoutBtn.addActionListener(e -> doLogout());

        header.add(titleLabel, BorderLayout.WEST);
        header.add(logoutBtn, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // --- Content Card ---
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(Color.white);
        card.setBorder(new CompoundBorder(
                new EmptyBorder(20, 20, 20, 20),
                new LineBorder(new Color(230, 232, 236))
        ));

        contentPanel = new JPanel(new BorderLayout());
        contentPanel.setOpaque(false);
        card.add(contentPanel, BorderLayout.CENTER);

        add(card, BorderLayout.CENTER);

        // --- Footer ---
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER));
        footer.setOpaque(false);
        JLabel foot = new JLabel("© 2025 ClubConnect  •  Empowering Campus Engagement");
        foot.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        foot.setForeground(new Color(120, 120, 120));
        footer.add(foot);
        add(footer, BorderLayout.SOUTH);

        // --- Load Role Dashboard ---
        loadDashboardForRole();
    }

    // ==============================
    // ROLE DASHBOARD LOADING
    // ==============================
    private void loadDashboardForRole() {
        String role = user.getRole() == null ? "" : user.getRole().trim().toUpperCase();

        contentPanel.removeAll();

        switch (role) {
            case "ADMIN", "ADMINISTRATOR" -> {
                // ✅ Load AdminDashboard panel inside same frame
                AdminDashboard adminPanel = new AdminDashboard(user);
               
                contentPanel.add(adminPanel, BorderLayout.CENTER);
            }

            case "LEADER", "CLUB_LEADER" -> {
                contentPanel.add(new LeaderDashboardPanel(user), BorderLayout.CENTER);
            }

            case "MEMBER" -> {
                contentPanel.add(new MemberDashboardPanel(user), BorderLayout.CENTER);
            }

            default -> {
                JPanel guestPanel = new JPanel(new BorderLayout());
                guestPanel.setOpaque(false);
                JLabel guestLabel = new JLabel(
                    "<html><center><b>Guest View</b><br/>Please log in or register to access clubs and events.</center></html>",
                    SwingConstants.CENTER
                );
                guestLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
                guestPanel.add(guestLabel, BorderLayout.CENTER);
                contentPanel.add(guestPanel, BorderLayout.CENTER);
            }
        }

        contentPanel.revalidate();
        contentPanel.repaint();
    }

    // ==============================
    // LOGOUT FUNCTIONALITY
    // ==============================
    private void doLogout() {
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Are you sure you want to logout?",
                "Logout Confirmation",
                JOptionPane.YES_NO_OPTION
        );

        if (confirm == JOptionPane.YES_OPTION) {
            dispose();
            SwingUtilities.invokeLater(() -> new LoginFrame().setVisible(true));
        }
    }

    // ==============================
    // STYLING HELPERS
    // ==============================
    private void styleLogoutButton(JButton btn) {
        btn.setFocusPainted(false);
        btn.setBackground(new Color(255, 255, 255));
        btn.setForeground(new Color(120, 120, 120)); // Changed to gray to match header
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setBorder(new EmptyBorder(6, 12, 6, 12));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }
}