package com.uniconnect.model;

import com.uniconnect.interfaces.Identifiable;
import com.uniconnect.interfaces.Notifiable;
import com.uniconnect.util.Constants;
import com.uniconnect.util.Validator;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Base class of all notifications. Subclasses decide how they are rendered.
 */
// OOP[Abstraction]: abstract class with abstract methods (render, getKind, getRelatedId) and shared concrete state
// OOP[Interfaces]: implements both Notifiable and Identifiable
public abstract class Notification implements Notifiable, Identifiable {

    private long id;
    private final long recipientId;
    private final String title;
    private final String body;
    private boolean read;
    private final LocalDateTime createdAt;

    /**
     * Creates a notification.
     *
     * @param id          id, 0 when not saved yet
     * @param recipientId the receiving user
     * @param title       short title
     * @param body        longer text
     * @param read        whether it was already read
     * @param createdAt   creation time
     */
    protected Notification(long id, long recipientId, String title, String body, boolean read,
                           LocalDateTime createdAt) {
        this.id = id;
        this.recipientId = recipientId;
        this.title = Validator.requireText("title", title, Constants.MAX_SHORT_TEXT_LENGTH);
        this.body = Validator.requireText("body", body, Constants.MAX_LONG_TEXT_LENGTH);
        this.read = read;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    /**
     * Returns the category.
     *
     * @return the kind
     */
    public abstract NotificationKind getKind();

    /**
     * Returns the id of the appointment or announcement this notification is about.
     *
     * @return the related id, 0 when there is none
     */
    public abstract long getRelatedId();

    @Override
    public long getId() {
        return id;
    }

    /**
     * Sets the id after saving.
     *
     * @param id the new id
     */
    public void setId(long id) {
        this.id = id;
    }

    @Override
    public long getRecipientId() {
        return recipientId;
    }

    /**
     * Returns the title.
     *
     * @return the title
     */
    public String getTitle() {
        return title;
    }

    /**
     * Returns the body text.
     *
     * @return the body
     */
    public String getBody() {
        return body;
    }

    /**
     * Tells whether the recipient has read it.
     *
     * @return {@code true} when read
     */
    public boolean isRead() {
        return read;
    }

    /** Marks the notification as read. */
    public void markRead() {
        read = true;
    }

    /**
     * Returns the creation time.
     *
     * @return the time
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        // OOP[instanceof and Casting]: classic instanceof test followed by an explicit cast
        if (!(o instanceof Notification) || getClass() != o.getClass()) {
            return false;
        }
        Notification other = (Notification) o;
        return id == other.id && recipientId == other.recipientId && createdAt.equals(other.createdAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, recipientId, createdAt);
    }

    @Override
    public String toString() {
        return render();
    }
}
