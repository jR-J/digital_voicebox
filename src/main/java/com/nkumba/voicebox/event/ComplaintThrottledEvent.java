package com.nkumba.voicebox.event;

public class ComplaintThrottledEvent extends VoiceBoxEvent {
    private final String reason;

    // Creates an event explaining why a complaint submission was blocked.
    public ComplaintThrottledEvent(Object source, String reason) {
        super(source);
        this.reason = reason;
    }

    // Returns the reason the submission was blocked.
    public String getReason() { return reason; }
}