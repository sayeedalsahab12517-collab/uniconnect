package com.uniconnect.model;

import com.uniconnect.exception.UnauthorizedActionException;
import com.uniconnect.interfaces.Identifiable;
import com.uniconnect.util.Constants;
import com.uniconnect.util.Validator;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;

/**
 * An academic inquiry between one student and one teacher with replies. Iterating it yields the
 * messages newest first.
 */
public class MessageThread implements Identifiable, Iterable<Message> {

    private long id;
    private final long studentId;
    private final long teacherId;
    private String subject;
    private final List<Message> messages = new ArrayList<>();
    // OOP[Collections]: HashSet of the user ids that still have to read the thread
    private final Set<Long> unreadFor = new HashSet<>();

    /**
     * Creates an empty thread.
     *
     * @param id        id, 0 when not saved yet
     * @param studentId the student
     * @param teacherId the teacher
     * @param subject   the subject line
     */
    public MessageThread(long id, long studentId, long teacherId, String subject) {
        this.id = id;
        this.studentId = studentId;
        this.teacherId = teacherId;
        this.subject = Validator.requireText("subject", subject, Constants.MAX_SHORT_TEXT_LENGTH);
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
     * Returns the student id.
     *
     * @return the student
     */
    public long getStudentId() {
        return studentId;
    }

    /**
     * Returns the teacher id.
     *
     * @return the teacher
     */
    public long getTeacherId() {
        return teacherId;
    }

    /**
     * Returns the subject.
     *
     * @return the subject line
     */
    public String getSubject() {
        return subject;
    }

    /**
     * Returns the messages oldest first.
     *
     * @return an unmodifiable view
     */
    public List<Message> getMessages() {
        return Collections.unmodifiableList(messages);
    }

    /**
     * Tells whether a user is the student or the teacher of this thread.
     *
     * @param userId the user id
     * @return {@code true} for participants
     */
    public boolean isParticipant(long userId) {
        return userId == studentId || userId == teacherId;
    }

    /**
     * Adds a message to the thread (used when loading and by {@link #reply}).
     * The other participant gets the thread marked unread.
     *
     * @param message the message
     */
    public void addMessage(Message message) {
        if (!isParticipant(message.getSenderId())) {
            throw new UnauthorizedActionException("Only the student or the teacher can write in this thread.");
        }
        messages.add(message);
        unreadFor.add(message.getSenderId() == studentId ? teacherId : studentId);
    }

    /**
     * Writes a reply.
     *
     * @param senderId the sender, must be a participant
     * @param body     the text
     * @param now      the current time
     * @return the new message
     */
    public Message reply(long senderId, String body, LocalDateTime now) {
        Message message = new Message(0L, senderId, body, now);
        addMessage(message);
        return message;
    }

    /**
     * Returns the newest message.
     *
     * @return the last message, empty for a new thread
     */
    public Optional<Message> latest() {
        return messages.isEmpty() ? Optional.empty() : Optional.of(messages.get(messages.size() - 1));
    }

    /**
     * Marks the thread as read by a user.
     *
     * @param userId the user id
     */
    public void markReadBy(long userId) {
        unreadFor.remove(userId);
    }

    /**
     * Tells whether the thread has unread messages for a user.
     *
     * @param userId the user id
     * @return {@code true} when unread
     */
    public boolean isUnreadFor(long userId) {
        return unreadFor.contains(userId);
    }

    /**
     * Returns an iterator over the messages, newest first.
     *
     * @return the iterator
     */
    // OOP[Collections]: Iterator interface implemented to make the thread usable in a for-each loop
    @Override
    public Iterator<Message> iterator() {
        return new NewestFirstIterator();
    }

    @Override
    public String toString() {
        return "Thread#" + id + " \"" + subject + "\" (" + messages.size() + " messages)";
    }

    // OOP[Nested Classes]: inner (non-static) class, it reads the outer thread's message list directly
    private class NewestFirstIterator implements Iterator<Message> {
        private int next = messages.size() - 1;

        @Override
        public boolean hasNext() {
            return next >= 0;
        }

        @Override
        public Message next() {
            if (!hasNext()) {
                throw new NoSuchElementException();
            }
            return messages.get(next--);
        }
    }
}
