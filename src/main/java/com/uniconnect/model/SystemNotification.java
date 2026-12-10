package com.uniconnect.model;

import com.uniconnect.interfaces.Notifiable;
import java.time.LocalDateTime;
import java.util.Locale;

/**
 * A message from the system itself, for example about an account change.
 */
public class SystemNotification extends Notification {

    /**
     * Creates the notification.
     *
     * @param id          id, 0 when not saved yet
     * @param recipientId the receiving user
     * @param title       short title
     * @param body        longer text
     * @param read        whether it was already read
     * @param createdAt   creation time
     */
    public SystemNotification(long id, long recipientId, String title, String body, boolean read,
                              LocalDateTime createdAt) {
        super(id, recipientId, title, body, read, createdAt);
    }

    @Override
    public NotificationKind getKind() {
        return NotificationKind.SYSTEM;
    }

    @Override
    public long getRelatedId() {
        return 0L;
    }

    /**
     * System messages are always urgent.
     *
     * @return {@code true}
     */
    @Override
    public boolean isUrgent() {
        return true;
    }

    @Override
    public String render() {
        return Notifiable.formatLine(getKind().getLabel().toUpperCase(Locale.ROOT), getTitle(), getBody());
    }
}
