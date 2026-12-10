package com.uniconnect.model;

import com.uniconnect.interfaces.Notifiable;
import java.time.LocalDateTime;

/**
 * Notification about an appointment event.
 */
// OOP[Inheritance]: Notification hierarchy, three subclasses extend the abstract base
public class AppointmentNotification extends Notification {

    private final long appointmentId;

    /**
     * Creates the notification.
     *
     * @param id            id, 0 when not saved yet
     * @param recipientId   the receiving user
     * @param title         short title
     * @param body          longer text
     * @param read          whether it was already read
     * @param createdAt     creation time
     * @param appointmentId the appointment concerned
     */
    public AppointmentNotification(long id, long recipientId, String title, String body, boolean read,
                                   LocalDateTime createdAt, long appointmentId) {
        super(id, recipientId, title, body, read, createdAt);
        this.appointmentId = appointmentId;
    }

    @Override
    public NotificationKind getKind() {
        return NotificationKind.APPOINTMENT;
    }

    @Override
    public long getRelatedId() {
        return appointmentId;
    }

    // OOP[Polymorphism-Overriding]: each Notification subclass renders itself differently
    @Override
    public String render() {
        return Notifiable.formatLine(getKind().getLabel(), getTitle(), getBody());
    }
}
