package com.nkumba.voicebox.technique;

import com.nkumba.voicebox.bus.VoiceBoxEventBus;
import com.nkumba.voicebox.event.EscalationTimeoutEvent;
import com.nkumba.voicebox.model.School;
import java.util.concurrent.*;

public class EscalationScheduler {
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);
    private final ConcurrentHashMap<String, ScheduledFuture<?>> activeTimers = new ConcurrentHashMap<>();

    // Schedules a reminder event for a complaint after the given delay.
    public void scheduleEscalation(String trackingCode, School targetSchool, long delaySeconds) {
        ScheduledFuture<?> timeoutTask = scheduler.schedule(() -> {
            EscalationTimeoutEvent timeoutEvent = new EscalationTimeoutEvent(
                this, trackingCode, targetSchool
            );
            VoiceBoxEventBus.getInstance().publish(timeoutEvent);
            activeTimers.remove(trackingCode);
        }, delaySeconds, TimeUnit.SECONDS);

        activeTimers.put(trackingCode, timeoutTask);
    }

    // Cancels the scheduled reminder for a complaint, if one exists.
    public void cancelEscalation(String trackingCode) {
        ScheduledFuture<?> task = activeTimers.remove(trackingCode);
        if (task != null) {
            task.cancel(true);
        }
    }
}