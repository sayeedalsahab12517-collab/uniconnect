package com.uniconnect.repository;

import com.uniconnect.exception.NotFoundException;
import com.uniconnect.model.Schedule;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of {@link ScheduleRepository}.
 */
public class JdbcScheduleRepository implements ScheduleRepository {
    private static final String COLUMNS = "id, teacher_id, day_of_week, start_time, end_time, course_code, room";

    private final Database database;

    /**
     * Creates the repository.
     *
     * @param database the database helper
     */
    public JdbcScheduleRepository(Database database) {
        this.database = database;
    }

    @Override
    public Schedule save(Schedule entry) {
        if (entry.getId() == 0L) {
            long id = database.insert("INSERT INTO schedules (teacher_id, day_of_week, start_time, end_time, "
                    + "course_code, room) VALUES (?, ?, ?, ?, ?, ?)", statement -> {
                        statement.setLong(1, entry.getTeacherId());
                        bindRest(statement, entry, 2);
                    });
            entry.setId(id);
            return entry;
        }
        int changed = database.update("UPDATE schedules SET day_of_week = ?, start_time = ?, end_time = ?, "
                + "course_code = ?, room = ? WHERE id = ?", statement -> {
                    bindRest(statement, entry, 1);
                    statement.setLong(6, entry.getId());
                });
        if (changed == 0) {
            throw NotFoundException.of("Schedule entry", entry.getId());
        }
        return entry;
    }

    @Override
    public Optional<Schedule> findById(long id) {
        return database.queryOne("SELECT " + COLUMNS + " FROM schedules WHERE id = ?",
                statement -> statement.setLong(1, id), JdbcScheduleRepository::map);
    }

    @Override
    public List<Schedule> findAll() {
        return database.queryList("SELECT " + COLUMNS + " FROM schedules ORDER BY teacher_id, start_time",
                Database.NO_PARAMETERS, JdbcScheduleRepository::map);
    }

    @Override
    public boolean deleteById(long id) {
        return database.update("DELETE FROM schedules WHERE id = ?", statement -> statement.setLong(1, id)) > 0;
    }

    @Override
    public List<Schedule> findByTeacher(long teacherId) {
        List<Schedule> entries = database.queryList("SELECT " + COLUMNS + " FROM schedules WHERE teacher_id = ?",
                statement -> statement.setLong(1, teacherId), JdbcScheduleRepository::map);
        entries.sort(java.util.Comparator.comparing(Schedule::getDayOfWeek)
                .thenComparing(entry -> entry.getTimeRange().getStart()));
        return entries;
    }

    private static void bindRest(java.sql.PreparedStatement statement, Schedule entry, int first)
            throws SQLException {
        statement.setString(first, entry.getDayOfWeek().name());
        statement.setString(first + 1, entry.getTimeRange().getStart().toString());
        statement.setString(first + 2, entry.getTimeRange().getEnd().toString());
        statement.setString(first + 3, entry.getCourseCode());
        statement.setString(first + 4, entry.getRoom());
    }

    private static Schedule map(ResultSet row) throws SQLException {
        return new Schedule(row.getLong("id"), row.getLong("teacher_id"), DayOfWeek.valueOf(row.getString("day_of_week")),
                LocalTime.parse(row.getString("start_time")), LocalTime.parse(row.getString("end_time")),
                row.getString("course_code"), row.getString("room"));
    }
}
