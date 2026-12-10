package com.uniconnect.service;

import com.uniconnect.exception.NotFoundException;
import com.uniconnect.exception.UnauthorizedActionException;
import com.uniconnect.model.MessageThread;
import com.uniconnect.model.Student;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.User;
import com.uniconnect.repository.MessageRepository;
import com.uniconnect.repository.UserRepository;
import com.uniconnect.util.Constants;
import com.uniconnect.util.DateTimeUtil;
import com.uniconnect.util.Validator;
import java.time.Clock;
import java.util.List;

/**
 * Academic inquiries: a student writes to a teacher and both can reply in the same thread.
 */
public class MessageService {
    private final MessageRepository messages;
    private final UserRepository users;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param messages message storage
     * @param users    user storage
     * @param clock    the time source
     */
    public MessageService(MessageRepository messages, UserRepository users, Clock clock) {
        this.messages = messages;
        this.users = users;
        this.clock = clock;
    }

    /**
     * A student opens a new inquiry thread with a teacher.
     *
     * @param actor     the signed-in student
     * @param teacherId the teacher
     * @param subject   the subject line
     * @param body      the first message
     * @return the new thread
     */
    public MessageThread startThread(User actor, long teacherId, String subject, String body) {
        Student student = Guard.student(actor);
        users.findById(teacherId).filter(Teacher.class::isInstance)
                .orElseThrow(() -> NotFoundException.of("Teacher", teacherId));
        MessageThread thread = new MessageThread(0L, student.getId(), teacherId, subject);
        thread.reply(student.getId(), Validator.requireText("body", body, Constants.MAX_LONG_TEXT_LENGTH),
                DateTimeUtil.now(clock));
        return messages.save(thread);
    }

    /**
     * Adds a reply to a thread. Only the two participants may write.
     *
     * @param actor    the signed-in student or teacher
     * @param threadId the thread
     * @param body     the reply text
     * @return the updated thread
     */
    public MessageThread reply(User actor, long threadId, String body) {
        MessageThread thread = participantThread(actor, threadId);
        thread.reply(actor.getId(), Validator.requireText("body", body, Constants.MAX_LONG_TEXT_LENGTH),
                DateTimeUtil.now(clock));
        return messages.save(thread);
    }

    /**
     * Opens a thread and marks it as read for the caller.
     *
     * @param actor    the signed-in student or teacher
     * @param threadId the thread
     * @return the thread with all messages
     */
    public MessageThread open(User actor, long threadId) {
        MessageThread thread = participantThread(actor, threadId);
        if (thread.isUnreadFor(actor.getId())) {
            thread.markReadBy(actor.getId());
            messages.save(thread);
        }
        return thread;
    }

    /**
     * Lists the caller's threads, most recent first.
     *
     * @param actor the signed-in student or teacher
     * @return the threads
     */
    public List<MessageThread> list(User actor) {
        return messages.findByParticipant(actor.getId());
    }

    /**
     * Counts the threads with unread messages for the caller.
     *
     * @param actor the signed-in user
     * @return the unread thread count
     */
    public long unreadCount(User actor) {
        return messages.countUnreadFor(actor.getId());
    }

    private MessageThread participantThread(User actor, long threadId) {
        MessageThread thread = messages.findById(threadId)
                .orElseThrow(() -> NotFoundException.of("Thread", threadId));
        if (!thread.isParticipant(actor.getId())) {
            throw new UnauthorizedActionException("You are not part of this conversation.");
        }
        return thread;
    }
}
