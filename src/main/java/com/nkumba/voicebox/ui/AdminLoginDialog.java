package com.nkumba.voicebox.ui;

import com.nkumba.voicebox.model.School;
import javax.swing.*;
import java.awt.*;

public class AdminLoginDialog extends JDialog {
    private static final Color BACKGROUND = new Color(241, 245, 249);
    private static final Color NAVY = new Color(30, 58, 84);
    private static final Color ACCENT = new Color(52, 112, 132);

    private boolean authenticated = false;
    private School selectedSchool = null; // null represents Super Admin (All Schools)

    private final JPasswordField passwordField = new JPasswordField(15);
    private final JComboBox<Object> schoolSelectBox = new JComboBox<>();

    // Builds a login dialog for selecting an admin role and school.
    public AdminLoginDialog(Frame parent) {
        super(parent, "Dean Portal Login", true);
        setLayout(new BorderLayout(10, 10));
        setSize(380, 240);
        setLocationRelativeTo(parent);
        getContentPane().setBackground(BACKGROUND);

        JPanel formPanel = new JPanel(new GridLayout(3, 2, 8, 8));
        formPanel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        formPanel.setBackground(BACKGROUND);

        schoolSelectBox.addItem("ALL SCHOOLS (Super Admin)");
        for (School s : School.values()) {
            schoolSelectBox.addItem(s);
        }

        JLabel roleLabel = new JLabel("Role / Faculty:");
        roleLabel.setForeground(NAVY);
        formPanel.add(roleLabel);
        formPanel.add(schoolSelectBox);
        JLabel passwordLabel = new JLabel("Admin Password:");
        passwordLabel.setForeground(NAVY);
        formPanel.add(passwordLabel);
        formPanel.add(passwordField);

        JButton loginBtn = new JButton("Login");
        loginBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        loginBtn.setBackground(ACCENT);
        loginBtn.setForeground(Color.WHITE);
        loginBtn.setFocusPainted(false);
        loginBtn.setOpaque(true);
        loginBtn.setBorderPainted(false);
        loginBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        loginBtn.setBorder(BorderFactory.createEmptyBorder(10, 16, 10, 16));
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 15, 10));
        buttonPanel.setBackground(BACKGROUND);
        buttonPanel.add(loginBtn);
        loginBtn.addActionListener(e -> attemptLogin());

        add(formPanel, BorderLayout.CENTER);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    // Checks the entered password and saves the selected admin school.
    private void attemptLogin() {
        String inputPass = new String(passwordField.getPassword());
        
        // Simple password check for demo
        if ("admin123".equals(inputPass) || "dean123".equals(inputPass)) {
            authenticated = true;
            Object selected = schoolSelectBox.getSelectedItem();
            if (selected instanceof School) {
                selectedSchool = (School) selected;
            } else {
                selectedSchool = null; // All Schools
            }
            dispose();
        } else {
            JOptionPane.showMessageDialog(this, "Invalid Password!", "Access Denied", JOptionPane.ERROR_MESSAGE);
        }
    }

    // Reports whether the login was successful.
    public boolean isAuthenticated() { return authenticated; }
    // Returns the selected school, or null for the all-schools role.
    public School getSelectedSchool() { return selectedSchool; }
}
