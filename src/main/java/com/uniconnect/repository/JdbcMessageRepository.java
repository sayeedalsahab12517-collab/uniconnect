package com.uniconnect.repository;

import com.uniconnect.exception.NotFoundException;
import com.uniconnect.model.Message;
import com.uniconnect.model.MessageThread;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * JDBC implementation of {@link MessageRepository}.
 */
public class JdbcMessageRepository implements MessageRepository {
    private static final String THREAD_COLUMNS = "id, student_id, teacher_id, subject";

    private final Database database;

    /**
     * Creates the repository.
     *
     * @param database the database helper
     */
    public JdbcMessageRepository(Database database) {
        this.database = database;
    }

    @Override
    public MessageThread save(MessageThread thread) {
        return database.inTransaction(() -> {
            if (thread.getId() == 0L) {
                long id = database.insert("INSERT INTO message_threads (student_id, teacher_id, subject) "
                        + "VALUES (?, ?, ?)", statement -> {
                            statement.setLong(1, thread.getStudentId());
                            statement.setLong(2, thread.getTeacherId());
                            statement.setString(3, thread.getSubject());
                        });
                thread.setId(id);
            }
            for (Message message : thread.getMessages()) {
                if (message.getId() == 0L) {
                    storeMessage(thread, message);
                }
            }
            syncUnreadMarks(thread);
            return thread;
        });
    }

    @Override
    public Optional<MessageThread> findById(long id) {
        Optional<MessageThread> found = database.queryOne(
                "SELECT " + THREAD_COLUMNS + " FROM message_threads WHERE id = ?",
                statement -> statement.setLong(1, id), JdbcMessageRepository::mapThread);
        found.ifPresent(this::loadMessagesAndMarks);
        return found;
    }

    @Override
    public List<MessageThread> findAll() {
        List<MessageThread> threads = database.queryList("SELECT " + THREAD_COLUMNS + " FROM message_threads",
                Database.NO_PARAMETERS, JdbcMessageRepository::mapThread);
        threads.forEach(this::loadMessagesAndMarks);
        return threads;
    }

    @Override
    public boolean deleteById(long id) {
        return database.update("DELETE FROM message_threads WHERE id = ?",
                statement -> statement.setLong(1, id)) > 0;
    }

    @Override
    public List<MessageThread> findByParticipant(long userId) {
        List<MessageThread> threads = database.queryList("SELECT " + THREAD_COLUMNS + " FROM message_threads "
                + "WHERE student_id = ? OR teacher_id = ?", statement -> {
                    statement.setLong(1, userId);
                    statement.setLong(2, userId);
                }, JdbcMessageRepository::mapThread);
        threads.forEach(this::loadMessagesAndMarks);
        // OOP[Comparable and Comparator]: comparator puts the thread with the newest message first
        threads.sort(Comparator.comparing((MessageThread t) -> t.latest().map(Message::getSentAt)
                .orElse(java.time.LocalDateTime.MIN)).reversed());
        return threads;
    }

    @Override
    public long countUnreadFor(long userId) {
        return database.count("SELECT COUNT(*) FROM thread_unread WHERE user_id = ?",
                statement -> statement.setLong(1, userId));
    }

    private void storeMessage(MessageThread thread, Message message) {
        long id = database.insert("INSERT INTO messages (thread_id, sender_id, body, sent_at) VALUES (?, ?, ?, ?)",
                statement -> {
                    statement.setLong(1, thread.getId());
                    statement.setLong(2, message.getSenderId());
                    statement.setString(3, message.getBody());
                    statement.setString(4, Database.toText(message.getSentAt()));
                });
        message.setId(id);
    }

    private void syncUnreadMarks(MessageThread thread) {
        database.update("DELETE FROM thread_unread WHERE thread_id = ?",
                statement -> statement.setLong(1, thread.getId()));
        for (long userId : new long[] {thread.getStudentId(), thread.getTeacherId()}) {
            if (thread.isUnreadFor(userId)) {
                database.update("INSERT INTO thread_unread (thread_id, user_id) VALUES (?, ?)", statement -> {
                    statement.setLong(1, thread.getId());
                    statement.setLong(2, userId);
                });
            }
        }
    }

    private void loadMessagesAndMarks(MessageThread thread) {
        List<Message> messages = database.queryList("SELECT id, sender_id, body, sent_at FROM messages "
                + "WHERE thread_id = ? ORDER BY sent_at, id", statement -> statement.setLong(1, thread.getId()),
                row -> new Message(row.getLong("id"), row.getLong("sender_id"), row.getString("body"),
                        Database.parseTimestamp(row.getString("sent_at"))));
        messages.forEach(thread::addMessage);
        Set<Long> unread = new HashSet<>(database.queryList("SELECT user_id FROM thread_unread WHERE thread_id = ?",
                statement -> statement.setLong(1, thread.getId()), row -> row.getLong("user_id")));
        for (long userId : new long[] {thread.getStudentId(), thread.getTeacherId()}) {
            if (!unread.contains(userId)) {
                thread.markReadBy(userId);
            }
        }
    }

    private static MessageThread mapThread(ResultSet row) throws SQLException {
        return new MessageThread(row.getLong("id"), row.getLong("student_id"), row.getLong("teacher_id"),
                row.getString("subject"));
    }

    /**
     * Loads a thread or fails.
     *
     * @param id the thread id
     * @return the thread
     */
    public MessageThread require(long id) {
        return findById(id).orElseThrow(() -> NotFoundException.of("Thread", id));
    }
}
