package com.nkumba.voicebox.ui;

import com.nkumba.voicebox.bus.VoiceBoxEventBus;
import com.nkumba.voicebox.database.DatabaseManager;
import com.nkumba.voicebox.event.ComplaintSubmittedEvent;
import com.nkumba.voicebox.event.ComplaintThrottledEvent;
import com.nkumba.voicebox.model.Complaint;
import com.nkumba.voicebox.model.School;
import com.nkumba.voicebox.technique.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Random;

public class StudentSubmissionPanel extends JPanel {
    private static final Color BACKGROUND = new Color(241, 245, 249);
    private static final Color NAVY = new Color(30, 58, 84);
    private static final Color ACCENT = new Color(52, 112, 132);
    private static final Color MUTED_TEXT = new Color(100, 116, 139);
    private static final Color BORDER = new Color(203, 213, 225);

    private final JComboBox<School> schoolComboBox = new JComboBox<>(School.values());
    private final JComboBox<String> categoryComboBox = new JComboBox<>(new String[]{
        "Academic Query", "Lecture Hall Facilities", "Sanitation & Water", "Timetable Collision", "General Suggestion",
    });
    private final JTextArea descriptionArea = new JTextArea(6, 25);
    private final JButton submitButton = new JButton("Submit Anonymous Feedback");
    private final JLabel statusLabel = new JLabel(" ", SwingConstants.CENTER);

    // Debouncer and Throttler to prevent rapid submissions and spam.
    private final EventDebouncer debouncer = new EventDebouncer(300);
    private final EventThrottler throttler = new EventThrottler(3, 30000);

    // Builds the form students use to submit feedback.
    public StudentSubmissionPanel() {
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(25, 25, 25, 25));
        setBackground(BACKGROUND);

        JPanel card = new JPanel();
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1),
            new EmptyBorder(25, 25, 25, 25)
        ));

        // Title Header
        JLabel titleLabel = new JLabel("Digital VoiceBox");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        titleLabel.setForeground(NAVY);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subTitleLabel = new JLabel("Strictly anonymous grievance & suggestion platform");
        subTitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subTitleLabel.setForeground(MUTED_TEXT);
        subTitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        card.add(titleLabel);
        card.add(subTitleLabel);
        card.add(Box.createRigidArea(new Dimension(0, 20)));

        // Form Fields
        card.add(createFormRow("Target School:", schoolComboBox));
        card.add(Box.createRigidArea(new Dimension(0, 12)));
        card.add(createFormRow("Category:", categoryComboBox));
        card.add(Box.createRigidArea(new Dimension(0, 12)));

        JLabel detailsLabel = new JLabel("Voice Details:");
        detailsLabel.setFont(new Font("SansSerif", Font.BOLD, 13));
        detailsLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(detailsLabel);
        card.add(Box.createRigidArea(new Dimension(0, 6)));

        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        descriptionArea.setForeground(NAVY);
        descriptionArea.setBackground(new Color(248, 250, 252));
        descriptionArea.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            new EmptyBorder(8, 8, 8, 8)
        ));

        JScrollPane scrollPane = new JScrollPane(descriptionArea);
        scrollPane.setAlignmentX(Component.LEFT_ALIGNMENT);
        scrollPane.setBorder(BorderFactory.createLineBorder(BORDER));
        card.add(scrollPane);

        card.add(Box.createRigidArea(new Dimension(0, 18)));

        // Style the submit button consistently across platforms.
        submitButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        submitButton.setPreferredSize(new Dimension(280, 42));
        submitButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        submitButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        submitButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        submitButton.setBackground(ACCENT);
        submitButton.setForeground(Color.WHITE);
        submitButton.setFocusPainted(false);
        submitButton.setOpaque(true);
        submitButton.setBorderPainted(false);
        submitButton.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));

        card.add(submitButton);
        card.add(Box.createRigidArea(new Dimension(0, 10)));

        statusLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        statusLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(statusLabel);

        add(card, BorderLayout.CENTER);

        submitButton.addActionListener(e -> debouncer.debounce(this::processSubmission));
    }

    // Creates one labeled row for a form input.
    private JPanel createFormRow(String labelText, JComponent field) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel label = new JLabel(labelText);
        label.setFont(new Font("SansSerif", Font.BOLD, 13));
        label.setForeground(NAVY);
        label.setPreferredSize(new Dimension(110, 28));

        row.add(label, BorderLayout.WEST);
        row.add(field, BorderLayout.CENTER);
        return row;
    }

    // Validates, stores, and publishes the student's feedback submission.
    private void processSubmission() {
        if (!throttler.allowExecution()) {
            statusLabel.setText("<html><font color='#dc2626'>Rate Limit Exceeded! Please wait before submitting again.</font></html>");
            VoiceBoxEventBus.getInstance().publish(new ComplaintThrottledEvent(this, "Spam limit threshold reached."));
            return;
        }

        String details = descriptionArea.getText().trim();
        if (details.isEmpty()) {
            statusLabel.setText("<html><font color='#dc2626'>Please write details before submitting.</font></html>");
            return;
        }

        String trackingCode = "NKB-" + (1000 + new Random().nextInt(9000));
        School school = (School) schoolComboBox.getSelectedItem();
        String category = (String) categoryComboBox.getSelectedItem();

        statusLabel.setText("<html><font color='#2563eb'>Processing submission asynchronously...</font></html>");

        // Attempt to save the complaint before publishing its submission event.
        Complaint newComplaint = new Complaint(trackingCode, school, category, details);
        DatabaseManager.saveComplaint(newComplaint);

        // Save an audit entry for the submission.
        String auditDetails = "Code: " + trackingCode + " | School: " + school.getDisplayName() + " | Category: " + category;
        DatabaseManager.saveAuditLog("COMPLAINT_SUBMITTED", auditDetails, newComplaint.getTimestamp());

        // Publish the event asynchronously so open admin panels can react.
        ComplaintSubmittedEvent event = new ComplaintSubmittedEvent(this, trackingCode, school, category, details);

        new AsyncSubmissionWorker(event, () -> {
            statusLabel.setText("<html><font color='#16a34a'>Submitted Successfully! Tracking Code: <b>" + trackingCode + "</b></font></html>");
            descriptionArea.setText("");
        }).execute();
    }
}
