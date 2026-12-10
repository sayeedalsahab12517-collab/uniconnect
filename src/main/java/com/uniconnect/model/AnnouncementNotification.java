package com.uniconnect.model;

import com.uniconnect.interfaces.Notifiable;
import java.time.LocalDateTime;

/**
 * Notification about a new announcement.
 */
public class AnnouncementNotification extends Notification {

    private final long announcementId;

    /**
     * Creates the notification.
     *
     * @param id             id, 0 when not saved yet
     * @param recipientId    the receiving user
     * @param title          short title
     * @param body           longer text
     * @param read           whether it was already read
     * @param createdAt      creation time
     * @param announcementId the announcement concerned
     */
    public AnnouncementNotification(long id, long recipientId, String title, String body, boolean read,
                                    LocalDateTime createdAt, long announcementId) {
        super(id, recipientId, title, body, read, createdAt);
        this.announcementId = announcementId;
    }

    @Override
    public NotificationKind getKind() {
        return NotificationKind.ANNOUNCEMENT;
    }

    @Override
    public long getRelatedId() {
        return announcementId;
    }

    @Override
    public String render() {
        return Notifiable.formatLine(getKind().getLabel(), getTitle(), getBody());
    }
}
