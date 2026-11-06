package com.nkumba.voicebox.ui;

import javax.swing.*;

public class StudentAppFrame extends JFrame {
    // Creates the window that contains the student feedback form.
    public StudentAppFrame() {
        setTitle("Digital VoiceBox - Student Portal");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(560, 620);
        setLocationRelativeTo(null);
        setContentPane(new StudentSubmissionPanel());
    }
}
