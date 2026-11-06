package com.nkumba.voicebox.event;

import com.nkumba.voicebox.model.School;

public class EscalationTimeoutEvent extends VoiceBoxEvent {
    private final String trackingCode;
    private final School targetSchool;

    // Creates an event for a complaint whose reminder timer expired.
    public EscalationTimeoutEvent(Object source, String trackingCode, School targetSchool) {
        super(source);
        this.trackingCode = trackingCode;
        this.targetSchool = targetSchool;
    }

    // Returns the tracking code of the complaint needing attention.
    public String getTrackingCode() { return trackingCode; }
    // Returns the school responsible for the complaint.
    public School getTargetSchool() { return targetSchool; }
}