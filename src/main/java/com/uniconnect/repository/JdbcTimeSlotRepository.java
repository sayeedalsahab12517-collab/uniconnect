package com.uniconnect.repository;

import com.uniconnect.exception.NotFoundException;
import com.uniconnect.model.SlotStatus;
import com.uniconnect.model.TimeSlot;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link TimeSlotRepository}.
 */
public class JdbcTimeSlotRepository implements TimeSlotRepository {
    private static final String COLUMNS = "id, teacher_id, slot_date, start_time, end_time, status";

    private final Database database;

    /**
     * Creates the repository.
     *
     * @param database the database helper
     */
    public JdbcTimeSlotRepository(Database database) {
        this.database = database;
    }

    @Override
    public TimeSlot save(TimeSlot slot) {
        if (slot.getId() == 0L) {
            long id = database.insert("INSERT INTO time_slots (teacher_id, slot_date, start_time, end_time, status) "
                    + "VALUES (?, ?, ?, ?, ?)", statement -> {
                        statement.setLong(1, slot.getTeacherId());
                        statement.setString(2, Database.toText(slot.getDate()));
                        statement.setString(3, slot.getStart().toString());
                        statement.setString(4, slot.getEnd().toString());
                        statement.setString(5, slot.getStatus().name());
                    });
            slot.setId(id);
            return slot;
        }
        int changed = database.update("UPDATE time_slots SET slot_date = ?, start_time = ?, end_time = ?, "
                + "status = ? WHERE id = ?", statement -> {
                    statement.setString(1, Database.toText(slot.getDate()));
                    statement.setString(2, slot.getStart().toString());
                    statement.setString(3, slot.getEnd().toString());
                    statement.setString(4, slot.getStatus().name());
                    statement.setLong(5, slot.getId());
                });
        if (changed == 0) {
            throw NotFoundException.of("Slot", slot.getId());
        }
        return slot;
    }

    @Override
    public Optional<TimeSlot> findById(long id) {
        return database.queryOne("SELECT " + COLUMNS + " FROM time_slots WHERE id = ?",
                statement -> statement.setLong(1, id), JdbcTimeSlotRepository::map);
    }

    @Override
    public List<TimeSlot> findAll() {
        return database.queryList("SELECT " + COLUMNS + " FROM time_slots ORDER BY slot_date, start_time",
                Database.NO_PARAMETERS, JdbcTimeSlotRepository::map);
    }

    @Override
    public boolean deleteById(long id) {
        return database.update("DELETE FROM time_slots WHERE id = ?", statement -> statement.setLong(1, id)) > 0;
    }

    @Override
    public List<TimeSlot> findByTeacherBetween(long teacherId, LocalDate from, LocalDate to) {
        return database.queryList("SELECT " + COLUMNS + " FROM time_slots WHERE teacher_id = ? "
                + "AND slot_date BETWEEN ? AND ? ORDER BY slot_date, start_time", statement -> {
                    statement.setLong(1, teacherId);
                    statement.setString(2, Database.toText(from));
                    statement.setString(3, Database.toText(to));
                }, JdbcTimeSlotRepository::map);
    }

    @Override
    public List<TimeSlot> findByTeacher(long teacherId) {
        return database.queryList("SELECT " + COLUMNS + " FROM time_slots WHERE teacher_id = ? "
                + "ORDER BY slot_date, start_time", statement -> statement.setLong(1, teacherId),
                JdbcTimeSlotRepository::map);
    }

    @Override
    public void updateStatus(long slotId, SlotStatus status) {
        database.update("UPDATE time_slots SET status = ? WHERE id = ?", statement -> {
            statement.setString(1, status.name());
            statement.setLong(2, slotId);
        });
    }

    @Override
    public long countAvailableFrom(long teacherId, LocalDate from) {
        return database.count("SELECT COUNT(*) FROM time_slots WHERE teacher_id = ? AND status = 'AVAILABLE' "
                + "AND slot_date >= ?", statement -> {
                    statement.setLong(1, teacherId);
                    statement.setString(2, Database.toText(from));
                });
    }

    private static TimeSlot map(ResultSet row) throws SQLException {
        return new TimeSlot(row.getLong("id"), row.getLong("teacher_id"), LocalDate.parse(row.getString("slot_date")),
                LocalTime.parse(row.getString("start_time")), LocalTime.parse(row.getString("end_time")),
                SlotStatus.valueOf(row.getString("status")));
    }
}
