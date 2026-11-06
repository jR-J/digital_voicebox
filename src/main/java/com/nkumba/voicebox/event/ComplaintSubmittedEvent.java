package com.nkumba.voicebox.event;

import com.nkumba.voicebox.model.School;

public class ComplaintSubmittedEvent extends VoiceBoxEvent {
    private final String trackingCode;
    private final School targetSchool;
    private final String category;
    private final String description;

    // Creates an event containing the details of a new complaint.
    public ComplaintSubmittedEvent(Object source, String trackingCode, School targetSchool, String category, String description) {
        super(source);
        this.trackingCode = trackingCode;
        this.targetSchool = targetSchool;
        this.category = category;
        this.description = description;
    }

    // Returns the complaint's tracking code.
    public String getTrackingCode() { return trackingCode; }
    // Returns the school selected for the complaint.
    public School getTargetSchool() { return targetSchool; }
    // Returns the complaint category.
    public String getCategory() { return category; }
    // Returns the submitted complaint text.
    public String getDescription() { return description; }
}