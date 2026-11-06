package com.nkumba.voicebox.ui;

import com.nkumba.voicebox.bus.VoiceBoxEventBus;
import com.nkumba.voicebox.database.DatabaseManager;
import com.nkumba.voicebox.event.ComplaintSubmittedEvent;
import com.nkumba.voicebox.event.EscalationTimeoutEvent;
import com.nkumba.voicebox.event.StatusUpdatedEvent;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

public class AuditLogPanel extends JPanel {
    private final DefaultTableModel tableModel;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    // Builds the audit log view and subscribes it to new system events.
    public AuditLogPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(new EmptyBorder(15, 15, 15, 15));
        setBackground(new Color(241, 245, 249));

        JLabel headerLabel = new JLabel("📜 System Security & Audit Log");
        headerLabel.setFont(new Font("SansSerif", Font.BOLD, 16));
        headerLabel.setForeground(new Color(15, 23, 42));

        String[] columns = {"Timestamp", "Event Type", "Event Description / Action Details"};
        tableModel = new DefaultTableModel(columns, 0) {
            // Keeps audit log rows read-only in the table.
            @Override
            public boolean isCellEditable(int row, int column) {
                return false; // Prevent edits through the table.
            }
        };

        JTable logTable = new JTable(tableModel);
        logTable.setFont(new Font("SansSerif", Font.PLAIN, 12));
        logTable.setRowHeight(24);
        logTable.getColumnModel().getColumn(0).setPreferredWidth(160);
        logTable.getColumnModel().getColumn(1).setPreferredWidth(180);
        logTable.getColumnModel().getColumn(2).setPreferredWidth(500);

        JScrollPane scrollPane = new JScrollPane(logTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240)));

        add(headerLabel, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        // Load historical audit logs from SQLite
        loadHistoricalLogs();

        // Subscribe to EventBus to log real-time actions permanently
        VoiceBoxEventBus bus = VoiceBoxEventBus.getInstance();

        bus.subscribe(ComplaintSubmittedEvent.class, e -> {
            String eventType = "COMPLAINT_SUBMITTED";
            String details = "Code: " + e.getTrackingCode() + " | School: " + e.getTargetSchool().getDisplayName() + " | Category: " + e.getCategory();
            long now = System.currentTimeMillis();

            DatabaseManager.saveAuditLog(eventType, details, now);
            addLogRow(now, eventType, details);
        });

        bus.subscribe(StatusUpdatedEvent.class, e -> {
            String eventType = "STATUS_CHANGED";
            String details = "Complaint " + e.getTrackingCode() + " updated to status: " + e.getNewStatus();
            long now = System.currentTimeMillis();

            DatabaseManager.saveAuditLog(eventType, details, now);
            addLogRow(now, eventType, details);
        });

        bus.subscribe(EscalationTimeoutEvent.class, e -> {
            String eventType = "ESCALATION_TRIGGERED";
            String details = "Unreviewed reminder triggered for complaint: " + e.getTrackingCode();
            long now = System.currentTimeMillis();

            DatabaseManager.saveAuditLog(eventType, details, now);
            addLogRow(now, eventType, details);
        });
    }

    // Loads saved audit entries into the table.
    private void loadHistoricalLogs() {
        tableModel.setRowCount(0);
        List<String[]> savedLogs = DatabaseManager.loadAllAuditLogs();
        for (String[] log : savedLogs) {
            String formattedTime = dateFormat.format(new Date(Long.parseLong(log[2])));
            tableModel.addRow(new Object[]{formattedTime, log[0], log[1]});
        }
    }

    // Adds a new audit entry to the top of the table.
    private void addLogRow(long timestamp, String eventType, String details) {
        SwingUtilities.invokeLater(() -> {
            String formattedTime = dateFormat.format(new Date(timestamp));
            tableModel.insertRow(0, new Object[]{formattedTime, eventType, details}); // Newest on top
        });
    }
}