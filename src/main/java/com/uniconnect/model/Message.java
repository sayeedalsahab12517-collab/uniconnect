package com.uniconnect.model;

import com.uniconnect.interfaces.Identifiable;
import com.uniconnect.util.Constants;
import com.uniconnect.util.Validator;
import java.time.LocalDateTime;
import java.util.Objects;

/**
 * One message inside an inquiry thread. Its text and sender never change.
 */
public final class Message implements Identifiable {

    private long id;
    private final long senderId;
    private final String body;
    private final LocalDateTime sentAt;

    /**
     * Creates a message.
     *
     * @param id       id, 0 when not saved yet
     * @param senderId id of the sender
     * @param body     the text
     * @param sentAt   when it was sent
     */
    public Message(long id, long senderId, String body, LocalDateTime sentAt) {
        this.id = id;
        this.senderId = senderId;
        this.body = Validator.requireText("body", body, Constants.MAX_LONG_TEXT_LENGTH);
        this.sentAt = Objects.requireNonNull(sentAt, "sentAt");
    }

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

    /**
     * Returns the sender id.
     *
     * @return the sender
     */
    public long getSenderId() {
        return senderId;
    }

    /**
     * Returns the text.
     *
     * @return the body
     */
    public String getBody() {
        return body;
    }

    /**
     * Returns when the message was sent.
     *
     * @return the time
     */
    public LocalDateTime getSentAt() {
        return sentAt;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Message other && id == other.id && senderId == other.senderId
                && sentAt.equals(other.sentAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, senderId, sentAt);
    }

    @Override
    public String toString() {
        return "Message#" + id + " from " + senderId + ": " + body;
    }
}
