package com.uniconnect.interfaces;

import com.uniconnect.model.AppointmentEvent;

/**
 * Observer that is told whenever something happens to an appointment.
 */
// OOP[Design Patterns]: Observer pattern - listener side, the publisher calls it
public interface AppointmentListener {

    /**
     * Called after an appointment event.
     *
     * @param event what happened
     */
    void onAppointmentEvent(AppointmentEvent event);
}
