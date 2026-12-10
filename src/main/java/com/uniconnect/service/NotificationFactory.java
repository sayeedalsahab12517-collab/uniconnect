package com.uniconnect.service;

import com.uniconnect.model.Announcement;
import com.uniconnect.model.AnnouncementNotification;
import com.uniconnect.model.AppointmentEvent;
import com.uniconnect.model.AppointmentNotification;
import com.uniconnect.model.AppointmentSnapshot;
import com.uniconnect.model.Notification;
import com.uniconnect.model.SystemNotification;
import java.time.LocalDateTime;

/**
 * Builds notifications for appointment events, announcements and system messages.
 */
// OOP[Design Patterns]: Factory pattern - one place decides which Notification subclass to create
public final class NotificationFactory {

    private NotificationFactory() {
    }

    /**
     * Builds the notification for the other party of an appointment event: a student's action notifies the
     * teacher and a teacher's action notifies the student.
     *
     * @param event the event
     * @param now   the current time
     * @return an unsaved notification (id 0)
     */
    public static Notification forAppointmentEvent(AppointmentEvent event, LocalDateTime now) {
        AppointmentSnapshot snapshot = event.getSnapshot();
        boolean studentActed = event.getActorId() == snapshot.getStudentId();
        long recipientId = studentActed ? snapshot.getTeacherId() : snapshot.getStudentId();
        String otherName = studentActed ? snapshot.getStudentName() : snapshot.getTeacherName();
        String title = titleFor(event.getType());
        String body = otherName + " - " + snapshot.getPurpose() + " on " + snapshot.getSlotStart().toLocalDate()
                + " at " + snapshot.getSlotStart().toLocalTime();
        return new AppointmentNotification(0L, recipientId, title, body, false, now, snapshot.getAppointmentId());
    }

    /**
     * Builds the notification a user receives for an announcement.
     *
     * @param announcement the announcement
     * @param recipientId  the receiving user
     * @param now          the current time
     * @return an unsaved notification (id 0)
     */
    public static Notification forAnnouncement(Announcement announcement, long recipientId, LocalDateTime now) {
        return new AnnouncementNotification(0L, recipientId, "New announcement: " + announcement.getTitle(),
                "Posted by " + announcement.getAuthorName(), false, now, announcement.getId());
    }

    /**
     * Builds a system notification.
     *
     * @param recipientId the receiving user
     * @param title       the title
     * @param body        the text
     * @param now         the current time
     * @return an unsaved notification (id 0)
     */
    public static Notification system(long recipientId, String title, String body, LocalDateTime now) {
        return new SystemNotification(0L, recipientId, title, body, false, now);
    }

    private static String titleFor(AppointmentEvent.Type type) {
        return switch (type) {
            case REQUESTED -> "New appointment request";
            case APPROVED -> "Appointment approved";
            case REJECTED -> "Appointment rejected";
            case RESCHEDULE_PROPOSED -> "New time proposed";
            case PROPOSAL_ACCEPTED -> "Proposed time accepted";
            case PROPOSAL_DECLINED -> "Proposed time declined";
            case CANCELLED -> "Appointment cancelled";
            case COMPLETED -> "Appointment completed";
        };
    }
}
