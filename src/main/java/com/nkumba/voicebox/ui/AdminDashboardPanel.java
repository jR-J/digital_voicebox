package com.nkumba.voicebox.ui;

import com.nkumba.voicebox.bus.VoiceBoxEventBus;
import com.nkumba.voicebox.database.DatabaseManager;
import com.nkumba.voicebox.event.ComplaintSubmittedEvent;
import com.nkumba.voicebox.event.EscalationTimeoutEvent;
import com.nkumba.voicebox.event.StatusUpdatedEvent;
import com.nkumba.voicebox.model.Complaint;
import com.nkumba.voicebox.model.School;
import com.nkumba.voicebox.technique.EscalationScheduler;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;


public class AdminDashboardPanel extends JPanel {
    private static final Color BACKGROUND = new Color(241, 245, 249);
    private static final Color NAVY = new Color(30, 58, 84);
    private static final Color ACCENT = new Color(52, 112, 132);
    private static final Color MUTED_TEXT = new Color(100, 116, 139);
    private static final Color BORDER = new Color(203, 213, 225);

    private final JComboBox<Object> filterSchoolBox = new JComboBox<>();
    private final JButton bellButton = new JButton("🔔 Notifications (0)");

    private final JPanel cardsContainerPanel = new JPanel();
    private final JScrollPane cardsScrollPane;

    // Complaint detail inspector.
    private final JLabel detailTitleLabel = new JLabel("Select a Voice card to inspect");
    private final JLabel detailSchoolLabel = new JLabel("-");
    private final JLabel detailCategoryLabel = new JLabel("-");
    private final JLabel detailStatusLabel = new JLabel("-");
    private final JLabel detailTimeLabel = new JLabel("-");
    private final JTextArea detailBodyArea = new JTextArea();

    private final JButton markReviewedButton = new JButton("Mark Under Review");
    private final JButton markResolvedButton = new JButton("Mark Resolved");
    private final JButton deleteButton = new JButton("🗑️ Delete Resolved voice");

    private final Map<String, Complaint> complaintsMap = new HashMap<>();
    private String currentlySelectedCode = null;

    private final EscalationScheduler escalationScheduler;
    private final School assignedSchool; // Null = Super Admin (All Schools)
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("MMM dd, yyyy • HH:mm");

    // Remind admins after this interval; currently set to 30 seconds for testing.
    private static final long REMINDER_INTERVAL_SECONDS = 30;
    private static final long RESOLVED_RETENTION_MILLIS = 10L * 1000L;
    private static final int RETENTION_CHECK_INTERVAL_MILLIS = 1000;
    private final javax.swing.Timer retentionTimer = new javax.swing.Timer(
            RETENTION_CHECK_INTERVAL_MILLIS,
            e -> purgeExpiredResolvedComplaints()
    );

    // Creates an all-schools dashboard.
    public AdminDashboardPanel(EscalationScheduler escalationScheduler) {
        this(escalationScheduler, null);
    }

    // Creates a dashboard filtered to a school, or all schools when null.
    public AdminDashboardPanel(EscalationScheduler escalationScheduler, School assignedSchool) {
        this.escalationScheduler = escalationScheduler;
        this.assignedSchool = assignedSchool;

        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(15, 15, 15, 15));
        setBackground(BACKGROUND);

        DatabaseManager.initializeDatabase();

        purgeExpiredResolvedComplaints();

        JPanel topHeader = createTopHeaderBar();

        cardsContainerPanel.setLayout(new BoxLayout(cardsContainerPanel, BoxLayout.Y_AXIS));
        cardsContainerPanel.setBackground(BACKGROUND);

        cardsScrollPane = new JScrollPane(cardsContainerPanel);
        cardsScrollPane.setBorder(BorderFactory.createEmptyBorder());
        cardsScrollPane.getVerticalScrollBar().setUnitIncrement(16);

        JPanel detailInspectorCard = createDetailCardPanel();

        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, cardsScrollPane, detailInspectorCard);
        splitPane.setResizeWeight(0.5);

        add(topHeader, BorderLayout.NORTH);
        add(splitPane, BorderLayout.CENTER);

        // Lock school filter if logged in as a specific Dean
        if (assignedSchool != null) {
            filterSchoolBox.setSelectedItem(assignedSchool);
            filterSchoolBox.setEnabled(false);
        }

        loadComplaintsAndResumeTimers();

        VoiceBoxEventBus bus = VoiceBoxEventBus.getInstance();
        bus.subscribe(ComplaintSubmittedEvent.class, this::onComplaintSubmitted);
        bus.subscribe(EscalationTimeoutEvent.class, this::onEscalationTimeout);

        // Buttons 
        markReviewedButton.addActionListener(e -> updateSelectedStatus("UNDER_REVIEW"));
        markResolvedButton.addActionListener(e -> updateSelectedStatus("RESOLVED"));
        deleteButton.addActionListener(e -> deleteSelectedComplaintIfResolved());

        deleteButton.setEnabled(false);
        bellButton.addActionListener(e -> showNotificationInboxDialog());
    }

    // Starts periodic retention checks when this panel is displayed.
    @Override
    public void addNotify() {
        super.addNotify();
        if (!retentionTimer.isRunning()) {
            retentionTimer.start();
        }
    }

    // Stops periodic retention checks when this panel is removed.
    @Override
    public void removeNotify() {
        retentionTimer.stop();
        super.removeNotify();
    }

    // Deletes expired resolved complaints and removes them from the dashboard.
    private void purgeExpiredResolvedComplaints() {
        try {
            List<String> expiredCodes =
                    DatabaseManager.purgeExpiredResolvedComplaints(RESOLVED_RETENTION_MILLIS);
            boolean dashboardChanged = false;
            for (String trackingCode : expiredCodes) {
                dashboardChanged |= complaintsMap.remove(trackingCode) != null;
                escalationScheduler.cancelEscalation(trackingCode);
                if (trackingCode.equals(currentlySelectedCode)) {
                    currentlySelectedCode = null;
                    detailTitleLabel.setText("Select a voice card to inspect");
                    detailSchoolLabel.setText("-");
                    detailCategoryLabel.setText("-");
                    detailTimeLabel.setText("-");
                    detailStatusLabel.setText("-");
                    detailBodyArea.setText("");
                    deleteButton.setEnabled(false);
                }
            }

            if (dashboardChanged) {
                updateNotificationCount();
                renderCardFeed();
            }
        } catch (SQLException e) {
            System.err.println("[DB ERROR] Failed to purge expired complaints: " + e.getMessage());
        }
    }

    // Builds the dashboard header and its school filter controls.
    private JPanel createTopHeaderBar() {
        JPanel bar = new JPanel(new BorderLayout(10, 10));
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(226, 232, 240), 1),
            new EmptyBorder(10, 15, 10, 15)
        ));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);

        String titleText = (assignedSchool != null) 
            ? "Dean Management — " + assignedSchool.getDisplayName() 
            : "Dean Feedback Management (Super Admin)";

        JLabel title = new JLabel(titleText);
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        title.setForeground(NAVY);

        filterSchoolBox.addItem("ALL SCHOOLS");
        for (School s : School.values()) {
            filterSchoolBox.addItem(s);
        }
        filterSchoolBox.addActionListener(e -> renderCardFeed());

        left.add(title);
        left.add(new JLabel(" Filter:"));
        left.add(filterSchoolBox);

        // Right side container for Bell + Logout Button
        JPanel rightActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightActions.setOpaque(false);

        bellButton.setFont(new Font("SansSerif", Font.BOLD, 13));
        bellButton.setFocusPainted(false);
        bellButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        styleButton(bellButton, new Color(248, 250, 252), NAVY);

        JButton logoutBtn = new JButton("🚪 Logout");
        logoutBtn.setFont(new Font("SansSerif", Font.BOLD, 12));
        styleButton(logoutBtn, Color.WHITE, NAVY);
        logoutBtn.addActionListener(e -> {
            Window ancestor = SwingUtilities.getWindowAncestor(this);
            if (ancestor instanceof AdminAppFrame) {
                // Triggers frame logout method
                ((AdminAppFrame) ancestor).dispose();
                
                // Re-prompt login
                AdminLoginDialog loginDialog = new AdminLoginDialog(null);
                loginDialog.setVisible(true);

                if (loginDialog.isAuthenticated()) {
                    AdminAppFrame newFrame = new AdminAppFrame(escalationScheduler, loginDialog.getSelectedSchool());
                    newFrame.setVisible(true);
                }
            }
        });

        rightActions.add(bellButton);
        rightActions.add(logoutBtn);

        bar.add(left, BorderLayout.WEST);
        bar.add(rightActions, BorderLayout.EAST);

        return bar;
    }

    // Builds the complaint detail inspector and its action buttons.
    private JPanel createDetailCardPanel() {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1),
            new EmptyBorder(15, 15, 15, 15)
        ));
        card.setBackground(Color.WHITE);

        JPanel header = new JPanel(new GridLayout(5, 1, 3, 3));
        header.setBackground(Color.WHITE);

        detailTitleLabel.setFont(new Font("SansSerif", Font.BOLD, 15));
        detailTitleLabel.setForeground(NAVY);

        detailSchoolLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        detailCategoryLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        detailTimeLabel.setFont(new Font("SansSerif", Font.ITALIC, 11));
        detailTimeLabel.setForeground(MUTED_TEXT);
        detailStatusLabel.setFont(new Font("SansSerif", Font.BOLD, 12));

        header.add(detailTitleLabel);
        header.add(detailSchoolLabel);
        header.add(detailCategoryLabel);
        header.add(detailTimeLabel);
        header.add(detailStatusLabel);

        detailBodyArea.setEditable(false);
        detailBodyArea.setLineWrap(true);
        detailBodyArea.setWrapStyleWord(true);
        detailBodyArea.setFont(new Font("SansSerif", Font.PLAIN, 13));
        detailBodyArea.setBackground(new Color(248, 250, 252));
        detailBodyArea.setBorder(new EmptyBorder(8, 8, 8, 8));

        
        JScrollPane bodyScroll = new JScrollPane(detailBodyArea);
        bodyScroll.setBorder(BorderFactory.createTitledBorder("Full voice Text"));

        JPanel actionPanel = new JPanel(new BorderLayout(5, 5));
        actionPanel.setBackground(Color.WHITE);

        JPanel workflowButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
        workflowButtons.setBackground(Color.WHITE);
        markReviewedButton.setFont(new Font("SansSerif", Font.BOLD, 11));
        markResolvedButton.setFont(new Font("SansSerif", Font.BOLD, 11));
        styleButton(markReviewedButton, ACCENT, Color.WHITE);
        styleButton(markResolvedButton, ACCENT, Color.WHITE);
        workflowButtons.add(markReviewedButton);
        workflowButtons.add(markResolvedButton);

        JPanel deleteContainer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        deleteContainer.setBackground(Color.WHITE);
        deleteButton.setFont(new Font("SansSerif", Font.BOLD, 11));
        deleteButton.setBackground(new Color(185, 75, 75));
        deleteButton.setForeground(Color.WHITE);
        deleteButton.setFocusPainted(false);
        deleteButton.setOpaque(true);
        deleteButton.setBorderPainted(false);
        deleteButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        deleteButton.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        deleteContainer.add(deleteButton);

        actionPanel.add(workflowButtons, BorderLayout.NORTH);
        actionPanel.add(deleteContainer, BorderLayout.SOUTH);

        card.add(header, BorderLayout.NORTH);
        card.add(bodyScroll, BorderLayout.CENTER);
        card.add(actionPanel, BorderLayout.SOUTH);

        return card;
    }


    // Loads saved complaints and schedules reminders for pending ones.
    private void loadComplaintsAndResumeTimers() {
        List<Complaint> savedList = DatabaseManager.loadAllComplaints();
        long currentTime = System.currentTimeMillis();

        List<Complaint> pendingList = new ArrayList<>();
        for (Complaint c : savedList) {
            complaintsMap.put(c.getTrackingCode(), c);
            
            // Include pending complaints for this dean, or all schools for the super admin.
            if ("PENDING".equals(c.getStatus()) && (assignedSchool == null || c.getTargetSchool() == assignedSchool)) {
                pendingList.add(c);
            }
        }
        // Process the oldest pending complaints first.
        pendingList.sort(Comparator.comparingLong(Complaint::getTimestamp));

        int staggerSeconds = 2; // Delay overdue reminders to avoid showing them all at once.
        for (Complaint c : pendingList) {
            long elapsedSeconds = (currentTime - c.getTimestamp()) / 1000;
            long delay = REMINDER_INTERVAL_SECONDS - elapsedSeconds;

            if (delay <= 0) {
                delay = staggerSeconds;
                staggerSeconds += 4; // Leave four seconds between overdue reminders.
            }

            escalationScheduler.scheduleEscalation(c.getTrackingCode(), c.getTargetSchool(), (int) delay);
        }

        updateNotificationCount();
        renderCardFeed();
    }

    // Rebuilds the complaint cards using the current school filter.
    private void renderCardFeed() {
        cardsContainerPanel.removeAll();
        Object selectedFilter = filterSchoolBox.getSelectedItem();

        List<Complaint> sortedList = new ArrayList<>(complaintsMap.values());
        sortedList.sort((c1, c2) -> Long.compare(c2.getTimestamp(), c1.getTimestamp()));

        for (Complaint c : sortedList) {
            boolean matchesSchool = (assignedSchool != null) 
                ? (c.getTargetSchool() == assignedSchool)
                : ("ALL SCHOOLS".equals(selectedFilter) || c.getTargetSchool() == selectedFilter);

            if (matchesSchool) {
                cardsContainerPanel.add(createComplaintCardItem(c));
                cardsContainerPanel.add(Box.createRigidArea(new Dimension(0, 10)));
            }
        }

        cardsContainerPanel.revalidate();
        cardsContainerPanel.repaint();
    }

    // Builds a dashboard card showing a complaint summary and actions.
    private JPanel createComplaintCardItem(Complaint c) {
        JPanel card = new JPanel(new BorderLayout(10, 8));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 95));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder("PENDING".equals(c.getStatus()) ? new Color(239, 68, 68) : BORDER, 1),
            new EmptyBorder(10, 12, 10, 12)
        ));

        JPanel left = new JPanel(new GridLayout(3, 1, 2, 2));
        left.setOpaque(false);

        JLabel codeLabel = new JLabel(c.getTrackingCode() + " • " + c.getTargetSchool().getDisplayName());
        codeLabel.setFont(new Font("SansSerif", Font.BOLD, 13));

        JLabel categoryLabel = new JLabel("Category: " + c.getCategory());
        categoryLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        categoryLabel.setForeground(MUTED_TEXT);

        String formattedTime = dateFormat.format(new Date(c.getTimestamp()));
        JLabel timeLabel = new JLabel("Submitted: " + formattedTime);
        timeLabel.setFont(new Font("SansSerif", Font.ITALIC, 11));
        timeLabel.setForeground(MUTED_TEXT);

        left.add(codeLabel);
        left.add(categoryLabel);
        left.add(timeLabel);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);

        JLabel statusBadge = new JLabel("[" + c.getStatus() + "]");
        statusBadge.setFont(new Font("SansSerif", Font.BOLD, 12));
        if ("PENDING".equals(c.getStatus())) statusBadge.setForeground(new Color(220, 38, 38));
        else if ("RESOLVED".equals(c.getStatus())) statusBadge.setForeground(new Color(22, 163, 74));
        else statusBadge.setForeground(new Color(37, 99, 235));

        JButton inspectBtn = new JButton("Inspect");
        inspectBtn.setFont(new Font("SansSerif", Font.BOLD, 11));
        styleButton(inspectBtn, ACCENT, Color.WHITE);
        inspectBtn.addActionListener(e -> displayComplaintDetails(c.getTrackingCode()));

        right.add(statusBadge);
        right.add(inspectBtn);

        card.add(left, BorderLayout.CENTER);
        card.add(right, BorderLayout.EAST);

        return card;
    }

    // Display the details of a selected complaint in the inspector panel.
    private void displayComplaintDetails(String trackingCode) {
        this.currentlySelectedCode = trackingCode;
        Complaint c = complaintsMap.get(trackingCode);
        if (c != null) {
            detailTitleLabel.setText("Tracking Code: " + c.getTrackingCode());
            detailSchoolLabel.setText("School: " + c.getTargetSchool().getDisplayName());
            detailCategoryLabel.setText("Category: " + c.getCategory());
            detailTimeLabel.setText("Submitted At: " + dateFormat.format(new Date(c.getTimestamp())));
            detailStatusLabel.setText("Status: " + c.getStatus());
            detailBodyArea.setText(c.getDescription());

            if ("RESOLVED".equals(c.getStatus())) {
                deleteButton.setEnabled(true);
                deleteButton.setToolTipText("Click to permanently delete resolved voice");
            } else {
                deleteButton.setEnabled(false);
                deleteButton.setToolTipText("Only voices marked as RESOLVED can be deleted");
            }
        }
    }

    // Adds a newly submitted complaint to this dashboard when it applies.
    private void onComplaintSubmitted(ComplaintSubmittedEvent event) {
        if (!complaintsMap.containsKey(event.getTrackingCode())) {
            Complaint c = new Complaint(event.getTrackingCode(), event.getTargetSchool(), event.getCategory(), event.getDescription());
            complaintsMap.put(event.getTrackingCode(), c);
            DatabaseManager.saveComplaint(c);

            updateNotificationCount();
            renderCardFeed();
            
            // Schedule a reminder only for the assigned dean's school, or for all schools.
            if (assignedSchool == null || event.getTargetSchool() == assignedSchool) {
                escalationScheduler.scheduleEscalation(event.getTrackingCode(), event.getTargetSchool(), (int) REMINDER_INTERVAL_SECONDS);
            }
        }
    }

    // Handle a reminder for a pending complaint in the assigned school.
    private void onEscalationTimeout(EscalationTimeoutEvent event) {
        Complaint c = complaintsMap.get(event.getTrackingCode());
        
        // Ignore the reminder if this dashboard is assigned to another school.
        if (c != null && "PENDING".equals(c.getStatus())) {
            if (assignedSchool != null && c.getTargetSchool() != assignedSchool) {
                return; // Ignore complaints assigned to other schools.
            }

            // Dynamic calculation of pending duration
            long currentTime = System.currentTimeMillis();
            long diffInMillis = currentTime - c.getTimestamp();
            long diffInDays = diffInMillis / (1000 * 60 * 60 * 24);
            long diffInHours = (diffInMillis / (1000 * 60 * 60)) % 24;

            String timePendingStr;
            if (diffInDays > 0) {
                timePendingStr = diffInDays + (diffInDays == 1 ? " day" : " days");
            } else {
                timePendingStr = diffInHours + (diffInHours == 1 ? " hour" : " hours");
            }

            String message = "Complaint <b>" + c.getTrackingCode() + "</b> from " + c.getTargetSchool().getDisplayName() + 
                             "<br>has been pending for <b>" + timePendingStr + "</b>!";
            // Show notification toast on the Event Dispatch Thread
            SwingUtilities.invokeLater(() -> {
                Window parentWindow = SwingUtilities.getWindowAncestor(this);
                if (parentWindow instanceof JFrame) {
                    NotificationToast.showNotification(
                        (JFrame) parentWindow,
                        "⏰ Unreviewed Reminder!",
                        message,
                        new Color(217, 119, 6)
                    );
                } else {
                    Frame[] frames = Frame.getFrames();
                    for (Frame f : frames) {
                        if (f.isVisible() && f instanceof JFrame) {
                            NotificationToast.showNotification(
                                (JFrame) f,
                                "⏰ Unreviewed Reminder!",
                                message,
                                new Color(217, 119, 6)
                            );
                            break;
                        }
                    }
                }
            });
        }
    }

    // Update the selected complaint status and persist the change.
    private void updateSelectedStatus(String newStatus) {
        if (currentlySelectedCode != null) {
            Complaint c = complaintsMap.get(currentlySelectedCode);
            if (c != null) {
                c.setStatus(newStatus);
                DatabaseManager.updateComplaintStatus(currentlySelectedCode, newStatus);
                escalationScheduler.cancelEscalation(currentlySelectedCode);

                updateNotificationCount();
                renderCardFeed();
                displayComplaintDetails(currentlySelectedCode);

                VoiceBoxEventBus.getInstance().publish(new StatusUpdatedEvent(this, currentlySelectedCode, c.getTargetSchool(), newStatus));
            }
        }
    }

    // Allow deletion only for resolved complaints.
    private void deleteSelectedComplaintIfResolved() {
        if (currentlySelectedCode != null) {
            Complaint c = complaintsMap.get(currentlySelectedCode);
            if (c != null && "RESOLVED".equals(c.getStatus())) {
                int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to delete resolved voice " + currentlySelectedCode + "?", "Confirm Permanent Deletion", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    DatabaseManager.deleteComplaint(currentlySelectedCode);
                    complaintsMap.remove(currentlySelectedCode);
                    escalationScheduler.cancelEscalation(currentlySelectedCode);

                    currentlySelectedCode = null;
                    updateNotificationCount();
                    renderCardFeed();
                    
                    // Clear the detail inspector after deletion.
                    detailTitleLabel.setText("Select a voice card to inspect");
                    detailSchoolLabel.setText("-");
                    detailCategoryLabel.setText("-");
                    detailTimeLabel.setText("-");
                    detailStatusLabel.setText("-");
                    detailBodyArea.setText("");
                    deleteButton.setEnabled(false);
                }
            } else {
                JOptionPane.showMessageDialog(this, "Action denied: Only voices marked as RESOLVED can be deleted.", "Restriction", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    // Update the badge with the number of pending complaints for this admin's assigned school, or all schools.
    private void updateNotificationCount() {
        long pendingCount = complaintsMap.values().stream()
                .filter(c -> "PENDING".equals(c.getStatus()))
                .filter(c -> assignedSchool == null || c.getTargetSchool() == assignedSchool)
                .count();

        bellButton.setText("🔔 Notifications (" + pendingCount + ")");
        bellButton.setForeground(pendingCount > 0 ? new Color(185, 75, 75) : NAVY);
    }

    // Show the inbox of pending complaints.
    private void showNotificationInboxDialog() {
        JDialog inboxDialog = new JDialog((Frame) SwingUtilities.getWindowAncestor(this), "Pending voice Inbox", true);
        inboxDialog.setSize(480, 400);
        inboxDialog.setLocationRelativeTo(this);

        JPanel inboxPanel = new JPanel();
        inboxPanel.setLayout(new BoxLayout(inboxPanel, BoxLayout.Y_AXIS));
        inboxPanel.setBorder(new EmptyBorder(12, 12, 12, 12));

        int pendingFound = 0;
        for (Complaint c : complaintsMap.values()) {
            if ("PENDING".equals(c.getStatus()) && (assignedSchool == null || c.getTargetSchool() == assignedSchool)) {
                pendingFound++;
                JPanel row = new JPanel(new BorderLayout(8, 8));
                row.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(new Color(239, 68, 68), 1),
                    new EmptyBorder(8, 10, 8, 10)
                ));

                String formattedTime = dateFormat.format(new Date(c.getTimestamp()));
                JLabel txt = new JLabel("<html><b>" + c.getTrackingCode() + "</b> - " + c.getCategory() + "<br><font color='gray'>" + c.getTargetSchool().getDisplayName() + " • " + formattedTime + "</font></html>");
                JButton openBtn = new JButton("View");
                styleButton(openBtn, ACCENT, Color.WHITE);

                openBtn.addActionListener(ev -> {
                    displayComplaintDetails(c.getTrackingCode());
                    inboxDialog.dispose();
                });

                row.add(txt, BorderLayout.CENTER);
                row.add(openBtn, BorderLayout.EAST);

                inboxPanel.add(row);
                inboxPanel.add(Box.createRigidArea(new Dimension(0, 8)));
            }
        }

        if (pendingFound == 0) {
            inboxPanel.add(new JLabel("No pending notifications."));
        }

        inboxDialog.add(new JScrollPane(inboxPanel));
        inboxDialog.setVisible(true);
    }

    private static void styleButton(JButton button, Color background, Color foreground) {
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFocusPainted(false);
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER),
            new EmptyBorder(7, 11, 7, 11)
        ));
    }
}