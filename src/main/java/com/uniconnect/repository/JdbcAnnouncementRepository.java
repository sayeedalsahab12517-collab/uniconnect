package com.uniconnect.repository;

import com.uniconnect.exception.NotFoundException;
import com.uniconnect.model.Announcement;
import com.uniconnect.model.Audience;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * JDBC implementation of {@link AnnouncementRepository}.
 */
public class JdbcAnnouncementRepository implements AnnouncementRepository {
    private static final String COLUMNS = "id, title, body, author_id, author_name, audience, department_code, "
            + "pinned, created_at, updated_at";

    private final Database database;

    /**
     * Creates the repository.
     *
     * @param database the database helper
     */
    public JdbcAnnouncementRepository(Database database) {
        this.database = database;
    }

    @Override
    public Announcement save(Announcement announcement) {
        if (announcement.getId() == 0L) {
            long id = database.insert("INSERT INTO announcements (title, body, author_id, author_name, audience, "
                    + "department_code, pinned, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    statement -> {
                        statement.setString(1, announcement.getTitle());
                        statement.setString(2, announcement.getBody());
                        statement.setLong(3, announcement.getAuthorId());
                        statement.setString(4, announcement.getAuthorName());
                        statement.setString(5, announcement.getAudience().name());
                        statement.setString(6, announcement.getDepartmentCode());
                        statement.setInt(7, announcement.isPinned() ? 1 : 0);
                        statement.setString(8, Database.toText(announcement.getCreatedAt()));
                        statement.setString(9, Database.toText(announcement.getUpdatedAt()));
                    });
            announcement.setId(id);
            return announcement;
        }
        int changed = database.update("UPDATE announcements SET title = ?, body = ?, audience = ?, "
                + "department_code = ?, pinned = ?, updated_at = ? WHERE id = ?", statement -> {
                    statement.setString(1, announcement.getTitle());
                    statement.setString(2, announcement.getBody());
                    statement.setString(3, announcement.getAudience().name());
                    statement.setString(4, announcement.getDepartmentCode());
                    statement.setInt(5, announcement.isPinned() ? 1 : 0);
                    statement.setString(6, Database.toText(announcement.getUpdatedAt()));
                    statement.setLong(7, announcement.getId());
                });
        if (changed == 0) {
            throw NotFoundException.of("Announcement", announcement.getId());
        }
        return announcement;
    }

    @Override
    public Optional<Announcement> findById(long id) {
        return database.queryOne("SELECT " + COLUMNS + " FROM announcements WHERE id = ?",
                statement -> statement.setLong(1, id), JdbcAnnouncementRepository::map);
    }

    @Override
    public List<Announcement> findAll() {
        return database.queryList("SELECT " + COLUMNS + " FROM announcements ORDER BY created_at DESC, id DESC",
                Database.NO_PARAMETERS, JdbcAnnouncementRepository::map);
    }

    @Override
    public boolean deleteById(long id) {
        return database.update("DELETE FROM announcements WHERE id = ?",
                statement -> statement.setLong(1, id)) > 0;
    }

    @Override
    public void markRead(long announcementId, long userId) {
        database.update("INSERT OR IGNORE INTO announcement_reads (announcement_id, user_id) VALUES (?, ?)",
                statement -> {
                    statement.setLong(1, announcementId);
                    statement.setLong(2, userId);
                });
    }

    @Override
    public Set<Long> readIdsOf(long userId) {
        return new HashSet<>(database.queryList("SELECT announcement_id FROM announcement_reads WHERE user_id = ?",
                statement -> statement.setLong(1, userId), row -> row.getLong("announcement_id")));
    }

    private static Announcement map(ResultSet row) throws SQLException {
        return new Announcement(row.getLong("id"), row.getString("title"), row.getString("body"),
                row.getLong("author_id"), row.getString("author_name"), Audience.valueOf(row.getString("audience")),
                row.getString("department_code"), row.getInt("pinned") == 1,
                Database.parseTimestamp(row.getString("created_at")),
                Database.parseTimestamp(row.getString("updated_at")));
    }
}
