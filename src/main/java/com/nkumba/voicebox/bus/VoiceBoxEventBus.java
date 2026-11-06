package com.nkumba.voicebox.bus;

import com.nkumba.voicebox.event.VoiceBoxEvent;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class VoiceBoxEventBus {
    private static final VoiceBoxEventBus INSTANCE = new VoiceBoxEventBus();
    private final Map<Class<? extends VoiceBoxEvent>, List<Consumer<? extends VoiceBoxEvent>>> listeners = new ConcurrentHashMap<>();

    // Prevents other classes from creating extra event bus instances.
    private VoiceBoxEventBus() {}

    // Returns the shared event bus instance.
    public static VoiceBoxEventBus getInstance() {
        return INSTANCE;
    }

    // Registers a listener for one type of event.
    public <T extends VoiceBoxEvent> void subscribe(Class<T> eventType, Consumer<T> listener) {
        listeners.computeIfAbsent(eventType, k -> new ArrayList<>()).add(listener);
    }

    // Sends an event to all listeners registered for its type.
    @SuppressWarnings("unchecked")
    public void publish(VoiceBoxEvent event) {
        List<Consumer<? extends VoiceBoxEvent>> eventListeners = listeners.get(event.getClass());
        if (eventListeners != null) {
            for (Consumer<? extends VoiceBoxEvent> listener : new ArrayList<>(eventListeners)) {
                try {
                    ((Consumer<VoiceBoxEvent>) listener).accept(event);
                } catch (Exception ex) {
                    System.err.println("[EVENT BUS ERROR] Handler failed for event " + event.getClass().getSimpleName() + ": " + ex.getMessage());
                }
            }
        }
    }
}