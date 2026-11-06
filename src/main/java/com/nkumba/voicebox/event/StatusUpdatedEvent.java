package com.nkumba.voicebox.event;

import com.nkumba.voicebox.model.School;

public class StatusUpdatedEvent extends VoiceBoxEvent {
    private final String trackingCode;
    private final School targetSchool;
    private final String newStatus;

    // Creates an event describing a complaint status change.
    public StatusUpdatedEvent(Object source, String trackingCode, School targetSchool, String newStatus) {
        super(source);
        this.trackingCode = trackingCode;
        this.targetSchool = targetSchool;
        this.newStatus = newStatus;
    }

    // Returns the tracking code of the updated complaint.
    public String getTrackingCode() { return trackingCode; }
    // Returns the school responsible for the complaint.
    public School getTargetSchool() { return targetSchool; }
    // Returns the complaint's updated status.
    public String getNewStatus() { return newStatus; }
}