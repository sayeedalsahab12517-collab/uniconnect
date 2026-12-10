package com.uniconnect.service;

import com.uniconnect.interfaces.AppointmentListener;
import com.uniconnect.model.AppointmentEvent;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Subject of the Observer pattern: tells every subscribed listener about appointment events.
 */
// OOP[Design Patterns]: Observer pattern - the publisher knows listeners only through the AppointmentListener interface
public class AppointmentEventPublisher {

    private static final Logger LOG = Logger.getLogger(AppointmentEventPublisher.class.getName());

    // OOP[Collections]: CopyOnWriteArrayList lets listeners subscribe while events are being published
    private final List<AppointmentListener> listeners = new CopyOnWriteArrayList<>();

    /**
     * Adds a listener.
     *
     * @param listener the listener
     */
    public void subscribe(AppointmentListener listener) {
        listeners.add(listener);
    }

    /**
     * Removes a listener.
     *
     * @param listener the listener
     */
    public void unsubscribe(AppointmentListener listener) {
        listeners.remove(listener);
    }

    /**
     * Sends an event to all listeners. A failing listener is logged and does not stop the others.
     *
     * @param event the event
     */
    public void publish(AppointmentEvent event) {
        for (AppointmentListener listener : listeners) {
            try {
                listener.onAppointmentEvent(event);
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "Appointment listener failed", e);
            }
        }
    }

    /**
     * Counts the subscribed listeners.
     *
     * @return the number of listeners
     */
    public int listenerCount() {
        return listeners.size();
    }
}
