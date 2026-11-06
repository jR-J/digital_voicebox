package com.nkumba.voicebox.model;

public class Complaint {
    private final String trackingCode;
    private final School targetSchool;
    private final String category;
    private final String description;
    private String status;
    private final long timestamp;

    // Constructor for brand new submissions (uses current time)
    public Complaint(String trackingCode, School targetSchool, String category, String description) {
        this.trackingCode = trackingCode;
        this.targetSchool = targetSchool;
        this.category = category;
        this.description = description;
        this.status = "PENDING";
        this.timestamp = System.currentTimeMillis();
    }

    // Constructor for loading from SQLite with exact original timestamp preserved
    public Complaint(String trackingCode, School targetSchool, String category, String description, long timestamp) {
        this.trackingCode = trackingCode;
        this.targetSchool = targetSchool;
        this.category = category;
        this.description = description;
        this.status = "PENDING";
        this.timestamp = timestamp;
    }

    // Returns the code used to identify this complaint.
    public String getTrackingCode() { return trackingCode; }
    // Returns the school selected for this complaint.
    public School getTargetSchool() { return targetSchool; }
    // Returns the complaint category.
    public String getCategory() { return category; }
    // Returns the complaint text.
    public String getDescription() { return description; }
    // Returns the complaint's current status.
    public String getStatus() { return status; }
    // Updates the complaint's current status.
    public void setStatus(String status) { this.status = status; }
    // Returns when the complaint was submitted.
    public long getTimestamp() { return timestamp; }
}
