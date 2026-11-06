package com.nkumba.voicebox.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public final class NotificationToast {
    // Prevents instances of this notification utility class.
    private NotificationToast() {
    }

    // Displays a short-lived notification beside the owner window.
    public static void showNotification(JFrame owner, String title, String message, Color accentColor) {
        JWindow toast = new JWindow(owner);
        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 5, 0, 0, accentColor),
            new EmptyBorder(12, 14, 12, 14)
        ));
        content.setBackground(Color.WHITE);

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, 14f));
        JLabel messageLabel = new JLabel("<html><body style='width: 260px'>" + message + "</body></html>");
        messageLabel.setFont(messageLabel.getFont().deriveFont(12f));

        content.add(titleLabel, BorderLayout.NORTH);
        content.add(messageLabel, BorderLayout.CENTER);
        content.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(203, 213, 225)),
            content.getBorder()
        ));
        toast.setContentPane(content);
        toast.pack();

        if (owner != null && owner.isShowing()) {
            Point location = owner.getLocationOnScreen();
            toast.setLocation(location.x + owner.getWidth() - toast.getWidth() - 20, location.y + 20);
        } else {
            Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
            toast.setLocation(screenSize.width - toast.getWidth() - 20, 20);
        }

        toast.setVisible(true);
        Timer timer = new Timer(10000, event -> toast.dispose());
        timer.setRepeats(false);
        timer.start();
    }
}
