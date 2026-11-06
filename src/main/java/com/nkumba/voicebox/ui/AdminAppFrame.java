package com.nkumba.voicebox.ui;

import com.nkumba.voicebox.bus.VoiceBoxEventBus;
import com.nkumba.voicebox.event.ComplaintSubmittedEvent;
import com.nkumba.voicebox.event.EscalationTimeoutEvent;
import com.nkumba.voicebox.model.School;
import com.nkumba.voicebox.technique.EscalationScheduler;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.prefs.Preferences;

public class AdminAppFrame extends JFrame {
    private TrayIcon trayIcon;
    private final EscalationScheduler escalationScheduler;

    // Store notification preferences between application runs.
    private final Preferences prefs = Preferences.userNodeForPackage(AdminAppFrame.class);
    private boolean desktopNotificationsEnabled;
    private final School assignedSchool;

    // Builds the admin window for the selected school or all schools.
   public AdminAppFrame(EscalationScheduler escalationScheduler, School assignedSchool) {
        this.escalationScheduler = escalationScheduler;
        this.assignedSchool = assignedSchool;
        
        // Load saved preference (defaults to true if first time running)
        this.desktopNotificationsEnabled = prefs.getBoolean("desktop_notifications_enabled", true);

        String windowTitle = (assignedSchool != null) 
            ? "University Admin — " + assignedSchool.getDisplayName() 
            : "University Admin (Super Admin Portal)";

        setTitle(windowTitle);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(1050, 700);
        setLocationRelativeTo(null);

        setupSystemTray();

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("SansSerif", Font.BOLD, 13));

        AdminDashboardPanel dashboardPanel = new AdminDashboardPanel(escalationScheduler, assignedSchool);
        AuditLogPanel auditLogPanel = new AuditLogPanel();
        tabbedPane.addTab("📥 Feedback Dashboard", dashboardPanel);
        tabbedPane.addTab("📜 System Audit Logs", auditLogPanel);
        
        // Settings Menu with persistent toggle state
        JMenuBar menuBar = new JMenuBar();
        JMenu settingsMenu = new JMenu("⚙️ Settings");
        JCheckBoxMenuItem toggleDesktopNotifs = new JCheckBoxMenuItem("Enable Desktop Tray Notifications", desktopNotificationsEnabled);
        
        toggleDesktopNotifs.addActionListener(e -> {
            this.desktopNotificationsEnabled = toggleDesktopNotifs.isSelected();
            
            // Save state and FORCE write to disk immediately
            prefs.putBoolean("desktop_notifications_enabled", this.desktopNotificationsEnabled);
            try {
                prefs.flush(); // Forces Java to write the preference to disk right now!
            } catch (Exception ex) {
                System.err.println("[PREFS ERROR] Could not save preference: " + ex.getMessage());
            }
            
            String state = desktopNotificationsEnabled ? "ENABLED" : "DISABLED";
            JOptionPane.showMessageDialog(this, "Desktop Tray Notifications are now " + state + ".", "Notification Settings", JOptionPane.INFORMATION_MESSAGE);
        });

        settingsMenu.add(toggleDesktopNotifs);

        // Account / Session Menu with Logout Option
        JMenu accountMenu = new JMenu("👤 Account");
        JMenuItem logoutItem = new JMenuItem("🚪 Logout");
        
        logoutItem.addActionListener(e -> handleLogout());
        
        accountMenu.add(logoutItem);

        menuBar.add(settingsMenu);
        menuBar.add(accountMenu);
        setJMenuBar(menuBar);

        add(tabbedPane, BorderLayout.CENTER);

        VoiceBoxEventBus bus = VoiceBoxEventBus.getInstance();

        // Subscribe to real-time complaint submissions.
        bus.subscribe(ComplaintSubmittedEvent.class, e -> {
            // Notify the super admin about all schools, or a dean about their assigned school.
            if (assignedSchool == null || e.getTargetSchool() == assignedSchool) {
                String title = "New Complaint Received!";
                String message = "School: " + e.getTargetSchool().getDisplayName() + " | Code: " + e.getTrackingCode();

                SwingUtilities.invokeLater(() -> {
                    NotificationToast.showNotification(
                        this,
                        "🔔 " + title,
                        "<b>School:</b> " + e.getTargetSchool().getDisplayName() + "<br><b>Code:</b> " + e.getTrackingCode(),
                        new Color(37, 99, 235)
                    );
                });

                if (desktopNotificationsEnabled) {
                    showOSTrayNotification(title, message, TrayIcon.MessageType.INFO);
                }
            }
        });

        // Subscribe to escalation timeout events
        bus.subscribe(EscalationTimeoutEvent.class, e -> {
            if (assignedSchool == null || e.getTargetSchool() == assignedSchool) {
                String title = "Unreviewed Reminder!";
                String message = "Complaint " + e.getTrackingCode() + " from " + e.getTargetSchool().getDisplayName() + " needs review!";

                if (desktopNotificationsEnabled) {
                    showOSTrayNotification(title, message, TrayIcon.MessageType.WARNING);
                }
            }
        });
    }

    // Adds the admin notification icon when the system tray is available.
    private void setupSystemTray() {
        if (!SystemTray.isSupported()) return;

        try {
            SystemTray tray = SystemTray.getSystemTray();

            Image trayImage = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2d = (Graphics2D) trayImage.getGraphics();
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setColor(new Color(37, 99, 235));
            g2d.fillRoundRect(0, 0, 16, 16, 4, 4);
            g2d.setColor(Color.WHITE);
            g2d.setFont(new Font("SansSerif", Font.BOLD, 10));
            g2d.drawString("VB", 2, 12);
            g2d.dispose();

            trayIcon = new TrayIcon(trayImage, "VoiceBox Admin");
            trayIcon.setImageAutoSize(true);

            trayIcon.addActionListener(e -> {
                setVisible(true);
                setState(JFrame.NORMAL);
                toFront();
            });

            tray.add(trayIcon);

            addWindowListener(new java.awt.event.WindowAdapter() {
                // Removes the tray icon when the admin window closes.
                @Override
                public void windowClosed(java.awt.event.WindowEvent windowEvent) {
                    try {
                        tray.remove(trayIcon);
                    } catch (Exception ignored) {}
                }
            });

        } catch (Exception e) {
            System.err.println("[TRAY ERROR] Could not initialize system tray: " + e.getMessage());
        }
    }

    // Shows a desktop notification if the tray icon is available.
    private void showOSTrayNotification(String title, String message, TrayIcon.MessageType type) {
        if (trayIcon != null) {
            trayIcon.displayMessage(title, message, type);
        }
    }

    // Handle logout and re-authentication
    private void handleLogout() {
        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Are you sure you want to log out of the Dean Portal?",
            "Confirm Logout",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.QUESTION_MESSAGE
        );

        if (confirm == JOptionPane.YES_OPTION) {
            // Clean up tray icon on logout
            if (trayIcon != null && SystemTray.isSupported()) {
                SystemTray.getSystemTray().remove(trayIcon);
            }

            // Dispose current dashboard window
            dispose();

            // Re-open login dialog on the Swing Event Dispatch Thread
            SwingUtilities.invokeLater(() -> {
                AdminLoginDialog loginDialog = new AdminLoginDialog(null);
                loginDialog.setVisible(true);

                if (loginDialog.isAuthenticated()) {
                    School school = loginDialog.getSelectedSchool();
                    // Launch new dashboard for newly logged-in Dean
                    AdminAppFrame newFrame = new AdminAppFrame(escalationScheduler, school);
                    newFrame.setVisible(true);
                }
            });
        }
    }
}
