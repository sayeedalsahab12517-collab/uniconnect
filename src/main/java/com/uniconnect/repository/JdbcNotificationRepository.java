package com.uniconnect.repository;

import com.uniconnect.model.AnnouncementNotification;
import com.uniconnect.model.AppointmentNotification;
import com.uniconnect.model.Notification;
import com.uniconnect.model.NotificationKind;
import com.uniconnect.model.SystemNotification;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link NotificationRepository}.
 */
public class JdbcNotificationRepository implements NotificationRepository {
    private static final String COLUMNS = "id, recipient_id, kind, title, body, is_read, related_id, created_at";

    private final Database database;

    /**
     * Creates the repository.
     *
     * @param database the database helper
     */
    public JdbcNotificationRepository(Database database) {
        this.database = database;
    }

    @Override
    public Notification save(Notification notification) {
        if (notification.getId() == 0L) {
            long id = database.insert("INSERT INTO notifications (recipient_id, kind, title, body, is_read, "
                    + "related_id, created_at) VALUES (?, ?, ?, ?, ?, ?, ?)", statement -> {
                        statement.setLong(1, notification.getRecipientId());
                        statement.setString(2, notification.getKind().name());
                        statement.setString(3, notification.getTitle());
                        statement.setString(4, notification.getBody());
                        statement.setInt(5, notification.isRead() ? 1 : 0);
                        statement.setLong(6, notification.getRelatedId());
                        statement.setString(7, Database.toText(notification.getCreatedAt()));
                    });
            notification.setId(id);
            return notification;
        }
        database.update("UPDATE notifications SET is_read = ? WHERE id = ?", statement -> {
            statement.setInt(1, notification.isRead() ? 1 : 0);
            statement.setLong(2, notification.getId());
        });
        return notification;
    }

    @Override
    public Optional<Notification> findById(long id) {
        return database.queryOne("SELECT " + COLUMNS + " FROM notifications WHERE id = ?",
                statement -> statement.setLong(1, id), JdbcNotificationRepository::map);
    }

    @Override
    public List<Notification> findAll() {
        return database.queryList("SELECT " + COLUMNS + " FROM notifications ORDER BY created_at DESC, id DESC",
                Database.NO_PARAMETERS, JdbcNotificationRepository::map);
    }

    @Override
    public boolean deleteById(long id) {
        return database.update("DELETE FROM notifications WHERE id = ?",
                statement -> statement.setLong(1, id)) > 0;
    }

    @Override
    public List<Notification> findByRecipient(long recipientId) {
        return database.queryList("SELECT " + COLUMNS + " FROM notifications WHERE recipient_id = ? "
                + "ORDER BY created_at DESC, id DESC", statement -> statement.setLong(1, recipientId),
                JdbcNotificationRepository::map);
    }

    @Override
    public long countUnread(long recipientId) {
        return database.count("SELECT COUNT(*) FROM notifications WHERE recipient_id = ? AND is_read = 0",
                statement -> statement.setLong(1, recipientId));
    }

    @Override
    public boolean markRead(long notificationId, long recipientId) {
        return database.update("UPDATE notifications SET is_read = 1 WHERE id = ? AND recipient_id = ?",
                statement -> {
                    statement.setLong(1, notificationId);
                    statement.setLong(2, recipientId);
                }) > 0;
    }

    @Override
    public void markAllRead(long recipientId) {
        database.update("UPDATE notifications SET is_read = 1 WHERE recipient_id = ?",
                statement -> statement.setLong(1, recipientId));
    }

    private static Notification map(ResultSet row) throws SQLException {
        long id = row.getLong("id");
        long recipient = row.getLong("recipient_id");
        String title = row.getString("title");
        String body = row.getString("body");
        boolean read = row.getInt("is_read") == 1;
        long related = row.getLong("related_id");
        LocalDateTime created = Database.parseTimestamp(row.getString("created_at"));
        // OOP[Runtime Polymorphism]: the method returns the parent type Notification, each case builds a different child
        return switch (NotificationKind.valueOf(row.getString("kind"))) {
            case APPOINTMENT -> new AppointmentNotification(id, recipient, title, body, read, created, related);
            case ANNOUNCEMENT -> new AnnouncementNotification(id, recipient, title, body, read, created, related);
            case SYSTEM -> new SystemNotification(id, recipient, title, body, read, created);
        };
    }
}
