package com.nkumba.voicebox.technique;

import javax.swing.SwingWorker;
import com.nkumba.voicebox.bus.VoiceBoxEventBus;
import com.nkumba.voicebox.event.ComplaintSubmittedEvent;

public class AsyncSubmissionWorker extends SwingWorker<Boolean, Void> {
    private final ComplaintSubmittedEvent event;
    private final Runnable onSuccess;

    // Sets up background event delivery and the action to run when it completes.
    public AsyncSubmissionWorker(ComplaintSubmittedEvent event, Runnable onSuccess) {
        this.event = event;
        this.onSuccess = onSuccess;
    }

    // Publishes the submission event away from the Swing UI thread.
    @Override
    protected Boolean doInBackground() throws Exception {
        // Run simulated submission work off the Swing Event Dispatch Thread (EDT).
        Thread.sleep(1000); // Simulate asynchronous post-submission work.
        VoiceBoxEventBus.getInstance().publish(event);
        return true;
    }

    // Runs the completion action on the Swing UI thread.
    @Override
    protected void done() {
        if (onSuccess != null) {
            onSuccess.run();
        }
    }
}