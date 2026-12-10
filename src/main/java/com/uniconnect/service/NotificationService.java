package com.uniconnect.service;

import com.uniconnect.exception.NotFoundException;
import com.uniconnect.interfaces.AppointmentListener;
import com.uniconnect.model.Announcement;
import com.uniconnect.model.AppointmentEvent;
import com.uniconnect.model.Notification;
import com.uniconnect.model.User;
import com.uniconnect.repository.NotificationRepository;
import com.uniconnect.util.DateTimeUtil;
import java.time.Clock;
import java.util.Collection;
import java.util.List;

/**
 * Creates and serves notifications. It is also the Observer that reacts to appointment events.
 */
// OOP[Design Patterns]: Observer pattern - NotificationService listens to AppointmentEventPublisher
public class NotificationService implements AppointmentListener {
    private final NotificationRepository notifications;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param notifications notification storage
     * @param clock         the time source
     */
    public NotificationService(NotificationRepository notifications, Clock clock) {
        this.notifications = notifications;
        this.clock = clock;
    }

    /**
     * Stores a notification for the other party of every appointment change (rule 5).
     *
     * @param event the appointment event
     */
    @Override
    public void onAppointmentEvent(AppointmentEvent event) {
        notifications.save(NotificationFactory.forAppointmentEvent(event, DateTimeUtil.now(clock)));
    }

    /**
     * Creates an announcement notification for each recipient except the author.
     *
     * @param announcement the new announcement
     * @param recipients   everyone who may see it
     */
    public void notifyAnnouncement(Announcement announcement, Collection<User> recipients) {
        for (User recipient : recipients) {
            if (recipient.getId() != announcement.getAuthorId()) {
                notifications.save(NotificationFactory.forAnnouncement(announcement, recipient.getId(),
                        DateTimeUtil.now(clock)));
            }
        }
    }

    /**
     * Lists a user's notifications, newest first.
     *
     * @param actor the signed-in user
     * @return the notifications (appointment, announcement and system kinds mixed)
     */
    public List<Notification> list(User actor) {
        // OOP[Runtime Polymorphism]: a List<Notification> holds AppointmentNotification, AnnouncementNotification and SystemNotification objects
        return notifications.findByRecipient(actor.getId());
    }

    /**
     * Counts a user's unread notifications.
     *
     * @param actor the signed-in user
     * @return the unread count
     */
    public long unreadCount(User actor) {
        return notifications.countUnread(actor.getId());
    }

    /**
     * Marks one of the user's notifications as read.
     *
     * @param actor          the signed-in user
     * @param notificationId the notification
     */
    public void markRead(User actor, long notificationId) {
        if (!notifications.markRead(notificationId, actor.getId())) {
            throw NotFoundException.of("Notification", notificationId);
        }
    }

    /**
     * Marks all of the user's notifications as read.
     *
     * @param actor the signed-in user
     */
    public void markAllRead(User actor) {
        notifications.markAllRead(actor.getId());
    }
}
