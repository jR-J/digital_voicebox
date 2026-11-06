package com.nkumba.voicebox.technique;

public class EventThrottler {
    private final long windowMillis;
    private final int maxAllowed;
    private int requestCount = 0;
    private long windowStart = System.currentTimeMillis();

    // Sets the maximum number of actions allowed in each time window.
    public EventThrottler(int maxAllowed, long windowMillis) {
        this.maxAllowed = maxAllowed;
        this.windowMillis = windowMillis;
    }

    // Returns whether another action is allowed in the current time window.
    public synchronized boolean allowExecution() {
        long now = System.currentTimeMillis();
        if (now - windowStart > windowMillis) {
            windowStart = now;
            requestCount = 0;
        }
        if (requestCount < maxAllowed) {
            requestCount++;
            return true;
        }
        return false; // Throttled
    }
}