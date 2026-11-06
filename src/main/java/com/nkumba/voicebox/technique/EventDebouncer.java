package com.nkumba.voicebox.technique;

import javax.swing.Timer;
import java.awt.event.ActionListener;

public class EventDebouncer {
    private final int delayMs;
    private Timer timer;

    // Sets how long to wait before running a debounced action.
    public EventDebouncer(int delayMs) {
        this.delayMs = delayMs;
    }

    // Restarts the timer so the action runs after input has paused.
    public void debounce(Runnable task) {
        if (timer != null && timer.isRunning()) {
            timer.stop(); // Reset delay countdown on rapid burst click
        }
        ActionListener taskPerformer = e -> {
            task.run();
            timer.stop();
        };
        timer = new Timer(delayMs, taskPerformer);
        timer.setRepeats(false);
        timer.start();
    }
}