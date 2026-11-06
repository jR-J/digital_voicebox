package com.nkumba.voicebox.event;

import java.util.EventObject;
import java.util.UUID;

public abstract class VoiceBoxEvent extends EventObject {
    private final String eventId;
    private final long timestamp;

    // Creates an event with a unique ID and the current time.
    public VoiceBoxEvent(Object source) {
        super(source);
        this.eventId = UUID.randomUUID().toString();
        this.timestamp = System.currentTimeMillis();
    }

    // Returns this event's unique ID.
    public String getEventId() { return eventId; }
    // Returns when this event was created.
    public long getTimestamp() { return timestamp; }
}