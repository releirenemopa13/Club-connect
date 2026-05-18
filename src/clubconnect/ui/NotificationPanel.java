package clubconnect.ui;

import clubconnect.dao.NotificationDAO;

import clubconnect.model.Notification;
import clubconnect.model.User;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * NotificationPanel - allows Leaders to send notifications and Admins to view all notifications.
 */
public class NotificationPanel extends JPanel {

    private User user;
    private JTextArea messageArea;
    private JButton sendBtn;
    private JList<String> notificationList;
    private DefaultListModel<String> listModel;

    private Integer clubId; // null for Admin global notifications

    public NotificationPanel(User user, Integer clubId) {
        this.user = user;
        this.clubId = clubId;

        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(10, 10, 10, 10));

        // --- Top: Send message area (only for Leader/Admin sending) ---
        if (user.getRole().equalsIgnoreCase("LEADER") || user.getRole().equalsIgnoreCase("ADMIN")) {
            JPanel sendPanel = new JPanel(new BorderLayout(5,5));
            messageArea = new JTextArea(3, 50);
            sendBtn = new JButton("Send Notification");
            sendBtn.addActionListener(e -> sendNotification());
            sendPanel.add(new JScrollPane(messageArea), BorderLayout.CENTER);
            sendPanel.add(sendBtn, BorderLayout.EAST);
            add(sendPanel, BorderLayout.NORTH);
        }

        // --- Center: List of notifications ---
        listModel = new DefaultListModel<>();
        notificationList = new JList<>(listModel);
        add(new JScrollPane(notificationList), BorderLayout.CENTER);

        loadNotifications();
    }

    /** Load notifications into the list */
    private void loadNotifications() {
        listModel.clear();
        List<Notification> notifications;
        if ("ADMIN".equalsIgnoreCase(user.getRole())) {
            notifications = NotificationDAO.getAllNotifications();
        } else if ("LEADER".equalsIgnoreCase(user.getRole()) && clubId != null) {
            notifications = NotificationDAO.getNotificationsByClub(clubId);
        } else {
            return; // Members currently cannot view notifications
        }

        for (Notification n : notifications) {
            String clubText = n.getClubId() != null ? "Club #" + n.getClubId() : "GLOBAL";
            listModel.addElement("[" + n.getCreatedAt() + "][" + clubText + "] " + n.getMessage());
        }
    }

    /** Send notification via DAO */
    private void sendNotification() {
        String msg = messageArea.getText().trim();
        if (msg.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Message cannot be empty.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        boolean success;
        if ("ADMIN".equalsIgnoreCase(user.getRole()) && clubId == null) {
            // Admin sending a global notification
            success = NotificationDAO.sendGlobalNotification(msg);
        } else {
            // Leader sending to own club
            success = NotificationDAO.sendNotification(clubId, msg);
        }

        if (success) {
            JOptionPane.showMessageDialog(this, "Notification sent successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
            messageArea.setText("");
            loadNotifications();
        } else {
            JOptionPane.showMessageDialog(this, "Failed to send notification.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
