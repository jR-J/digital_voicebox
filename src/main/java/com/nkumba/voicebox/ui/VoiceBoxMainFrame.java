package com.nkumba.voicebox.ui;

import com.nkumba.voicebox.technique.EscalationScheduler;

import javax.swing.*;
import java.awt.*;

public class VoiceBoxMainFrame extends JFrame {
    // Creates a window with the student form and admin dashboard side by side.
    public VoiceBoxMainFrame() {
        setTitle("Digital VoiceBox - System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1000, 750);
        setLocationRelativeTo(null);

        EscalationScheduler escalationScheduler = new EscalationScheduler();

        JSplitPane mainSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT);
        JSplitPane topSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);

        topSplit.setLeftComponent(new StudentSubmissionPanel());
        topSplit.setRightComponent(new AdminDashboardPanel(escalationScheduler));
        topSplit.setResizeWeight(0.4);

        mainSplit.setTopComponent(topSplit);
        mainSplit.setBottomComponent(new AuditLogPanel());
        mainSplit.setResizeWeight(0.65);

        add(mainSplit, BorderLayout.CENTER);
    }
}
