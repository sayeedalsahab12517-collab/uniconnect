package com.uniconnect.repository;

import com.uniconnect.interfaces.Repository;
import com.uniconnect.model.MessageThread;
import java.util.List;

/**
 * Storage contract for inquiry threads. Saving a thread also stores its new messages and unread marks.
 */
public interface MessageRepository extends Repository<MessageThread> {

    /**
     * Lists the threads a user takes part in, most recently active first.
     *
     * @param userId the student or teacher
     * @return the threads with all messages
     */
    List<MessageThread> findByParticipant(long userId);

    /**
     * Counts the threads with unread messages for a user.
     *
     * @param userId the user
     * @return number of unread threads
     */
    long countUnreadFor(long userId);
}
