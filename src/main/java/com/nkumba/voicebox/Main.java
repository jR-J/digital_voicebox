package com.nkumba.voicebox;

import com.nkumba.voicebox.technique.EscalationScheduler;
import com.nkumba.voicebox.ui.AdminAppFrame;
import com.nkumba.voicebox.ui.AdminLoginDialog;
import com.nkumba.voicebox.ui.StudentAppFrame;
import com.nkumba.voicebox.ui.VoiceBoxMainFrame;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

public class Main {
    private static final Color NAVY = new Color(30, 58, 84);
    private static final Color BACKGROUND = new Color(241, 245, 249);
    private static final Color ACCENT = new Color(52, 112, 132);
    private static final EscalationScheduler escalationScheduler = new EscalationScheduler();

    // Opens the launcher and displays the available student and admin portals.
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {}

            JFrame launcher = new JFrame("VoiceBox System Launcher");
            launcher.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            launcher.setSize(440, 300);
            launcher.setLocationRelativeTo(null);
            launcher.getContentPane().setBackground(BACKGROUND);

            JPanel panel = new JPanel(new GridLayout(4, 1, 10, 10));
            panel.setBorder(new EmptyBorder(20, 20, 20, 20));
            panel.setBackground(BACKGROUND);

            JLabel title = new JLabel("Digital VoiceBox", SwingConstants.CENTER);
            title.setFont(new Font("SansSerif", Font.BOLD, 18));
            title.setForeground(NAVY);

            JButton launchStudentBtn = new JButton("Student Anonymous Portal");
            JButton launchAdminBtn = new JButton("Admin / Dean Login Portal");
            JButton launchCombinedBtn = new JButton("Combined Student/Admin View");

            launchStudentBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
            launchAdminBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
            launchCombinedBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
            styleButton(launchStudentBtn, Color.WHITE, NAVY);
            styleButton(launchAdminBtn, Color.WHITE, NAVY);
            styleButton(launchCombinedBtn, Color.WHITE, NAVY);

            launchStudentBtn.addActionListener(e -> new StudentAppFrame().setVisible(true));

            launchAdminBtn.addActionListener(e -> {
                AdminLoginDialog loginDialog = new AdminLoginDialog(launcher);
                loginDialog.setVisible(true);
                if (loginDialog.isAuthenticated()) {
                    new AdminAppFrame(escalationScheduler, loginDialog.getSelectedSchool()).setVisible(true);
                }
            });

            launchCombinedBtn.addActionListener(e -> new VoiceBoxMainFrame().setVisible(true));

            panel.add(title);
            panel.add(launchStudentBtn);
            panel.add(launchAdminBtn);
            panel.add(launchCombinedBtn);

            launcher.add(panel);
            launcher.setVisible(true);
        });
    }

    private static void styleButton(JButton button, Color background, Color foreground) {
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setContentAreaFilled(true);
        button.setBorderPainted(true);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(ACCENT, 1),
            new EmptyBorder(10, 14, 10, 14)
        ));
        button.setPreferredSize(new Dimension(0, 46));
        button.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseEntered(java.awt.event.MouseEvent e) {
                button.setBackground(new Color(230, 240, 244));
            }

            @Override
            public void mouseExited(java.awt.event.MouseEvent e) {
                button.setBackground(background);
            }
        });
    }
}