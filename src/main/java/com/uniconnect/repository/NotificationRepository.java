package com.uniconnect.repository;

import com.uniconnect.interfaces.Repository;
import com.uniconnect.model.Notification;
import java.util.List;

/**
 * Storage contract for notifications.
 */
public interface NotificationRepository extends Repository<Notification> {

    /**
     * Lists the notifications of a user, newest first.
     *
     * @param recipientId the user
     * @return the notifications
     */
    List<Notification> findByRecipient(long recipientId);

    /**
     * Counts unread notifications of a user.
     *
     * @param recipientId the user
     * @return the unread count
     */
    long countUnread(long recipientId);

    /**
     * Marks one notification of a user as read.
     *
     * @param notificationId the notification
     * @param recipientId    its owner
     * @return {@code true} when a notification of that user was updated
     */
    boolean markRead(long notificationId, long recipientId);

    /**
     * Marks every notification of a user as read.
     *
     * @param recipientId the user
     */
    void markAllRead(long recipientId);
}
