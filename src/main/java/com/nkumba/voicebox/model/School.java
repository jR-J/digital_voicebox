package com.nkumba.voicebox.model;

public enum School {
    COMPUTING_AND_INFORMATICS("School of Computing & Informatics"),
    BUSINESS_ADMINISTRATION("School of Business Administration"),
    SCIENCES("School of Sciences"),
    LAW("School of Law"),
    EDUCATION("School of Education"),
    INDUSTRIAL_ARTS_DESIGN("School of Industrial Arts and Design"),
    SOCIAL_SCIENCES("School of Social Sciences");

    private final String displayName;

    // Sets the display name used for this school in the application.
    School(String displayName) {
        this.displayName = displayName;
    }

    // Returns the school's user-facing name.
    public String getDisplayName() {
        return displayName;
    }

    // Uses the display name when the enum is shown as text.
    @Override
    public String toString() {
        return displayName;
    }
}