package com.uniconnect.repository;

import com.uniconnect.exception.ConflictException;
import com.uniconnect.exception.NotFoundException;
import com.uniconnect.exception.SlotAlreadyBookedException;
import com.uniconnect.model.Appointment;
import com.uniconnect.model.AppointmentStatus;
import com.uniconnect.model.Student;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.TimeSlot;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * JDBC implementation of {@link AppointmentRepository}.
 * The partial UNIQUE index {@code uq_one_active_per_slot} is the database-level guard against double booking.
 */
public class JdbcAppointmentRepository implements AppointmentRepository {
    private static final String COLUMNS = "a.id, a.student_id, a.teacher_id, a.slot_id, a.proposed_slot_id, "
            + "a.purpose, a.status, a.teacher_note, a.created_at, a.updated_at";
    private static final String FROM = " FROM appointments a ";

    private final Database database;
    private final UserRepository users;
    private final TimeSlotRepository slots;

    /**
     * Creates the repository.
     *
     * @param database the database helper
     * @param users    used to load the student and teacher of each appointment
     * @param slots    used to load the slots of each appointment
     */
    // OOP[SOLID]: DIP - the repository depends on the UserRepository and TimeSlotRepository interfaces, not on JDBC classes
    public JdbcAppointmentRepository(Database database, UserRepository users, TimeSlotRepository slots) {
        this.database = database;
        this.users = users;
        this.slots = slots;
    }

    @Override
    public Appointment save(Appointment appointment) {
        try {
            if (appointment.getId() == 0L) {
                return insertBooking(appointment);
            }
            updateBooking(appointment);
            return appointment;
        } catch (SlotAlreadyBookedException e) {
            throw new ConflictException("That slot is already taken.");
        }
    }

    @Override
    public Appointment insertBooking(Appointment appointment) throws SlotAlreadyBookedException {
        try {
            long id = database.insert("INSERT INTO appointments (student_id, teacher_id, slot_id, proposed_slot_id, "
                    + "purpose, status, teacher_note, created_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                    statement -> {
                        statement.setLong(1, appointment.getStudent().getId());
                        statement.setLong(2, appointment.getTeacher().getId());
                        bindShared(statement, appointment, 3);
                        statement.setString(8, Database.toText(appointment.getCreatedAt()));
                        statement.setString(9, Database.toText(appointment.getUpdatedAt()));
                    });
            appointment.setId(id);
            return appointment;
        } catch (ConflictException e) {
            throw new SlotAlreadyBookedException(appointment.getSlot().getId());
        }
    }

    @Override
    public void updateBooking(Appointment appointment) throws SlotAlreadyBookedException {
        try {
            int changed = database.update("UPDATE appointments SET slot_id = ?, proposed_slot_id = ?, purpose = ?, "
                    + "status = ?, teacher_note = ?, updated_at = ? WHERE id = ?", statement -> {
                        bindShared(statement, appointment, 1);
                        statement.setString(6, Database.toText(appointment.getUpdatedAt()));
                        statement.setLong(7, appointment.getId());
                    });
            if (changed == 0) {
                throw NotFoundException.of("Appointment", appointment.getId());
            }
        } catch (ConflictException e) {
            throw new SlotAlreadyBookedException(appointment.getSlot().getId());
        }
    }

    @Override
    public Optional<Appointment> findById(long id) {
        return database.queryOne("SELECT " + COLUMNS + FROM + "WHERE a.id = ?",
                statement -> statement.setLong(1, id), this::map);
    }

    @Override
    public List<Appointment> findAll() {
        return database.queryList("SELECT " + COLUMNS + FROM + "ORDER BY a.created_at DESC, a.id DESC",
                Database.NO_PARAMETERS, this::map);
    }

    @Override
    public boolean deleteById(long id) {
        return database.update("DELETE FROM appointments WHERE id = ?", statement -> statement.setLong(1, id)) > 0;
    }

    @Override
    public List<Appointment> findByStudent(long studentId) {
        return database.queryList("SELECT " + COLUMNS + FROM + "WHERE a.student_id = ? "
                + "ORDER BY a.created_at DESC, a.id DESC", statement -> statement.setLong(1, studentId), this::map);
    }

    @Override
    public List<Appointment> findByTeacher(long teacherId) {
        return database.queryList("SELECT " + COLUMNS + FROM + "WHERE a.teacher_id = ? "
                + "ORDER BY a.created_at DESC, a.id DESC", statement -> statement.setLong(1, teacherId), this::map);
    }

    @Override
    public long countActiveForStudentOn(long studentId, LocalDate date) {
        return database.count("SELECT COUNT(*) FROM appointments a JOIN time_slots s ON s.id = a.slot_id "
                + "WHERE a.student_id = ? AND s.slot_date = ? AND a.status IN ('PENDING', 'APPROVED')", statement -> {
                    statement.setLong(1, studentId);
                    statement.setString(2, Database.toText(date));
                });
    }

    @Override
    public boolean slotHasActiveAppointment(long slotId) {
        return database.count("SELECT COUNT(*) FROM appointments WHERE slot_id = ? "
                + "AND status IN ('PENDING', 'APPROVED', 'RESCHEDULE_PROPOSED')",
                statement -> statement.setLong(1, slotId)) > 0;
    }

    @Override
    public boolean slotHasApprovedAppointment(long slotId) {
        return database.count("SELECT COUNT(*) FROM appointments WHERE slot_id = ? AND status = 'APPROVED'",
                statement -> statement.setLong(1, slotId)) > 0;
    }

    @Override
    public List<Appointment> findApprovedEndedBefore(LocalDateTime now) {
        String date = Database.toText(now.toLocalDate());
        String time = now.toLocalTime().withSecond(0).withNano(0).toString();
        return database.queryList("SELECT " + COLUMNS + FROM + "JOIN time_slots s ON s.id = a.slot_id "
                + "WHERE a.status = 'APPROVED' AND (s.slot_date < ? OR (s.slot_date = ? AND s.end_time <= ?))",
                statement -> {
                    statement.setString(1, date);
                    statement.setString(2, date);
                    statement.setString(3, time);
                }, this::map);
    }

    @Override
    public Map<AppointmentStatus, Long> countByStatus() {
        // OOP[Collections]: EnumMap keeps the statuses in their declared order
        Map<AppointmentStatus, Long> result = new EnumMap<>(AppointmentStatus.class);
        for (AppointmentStatus status : AppointmentStatus.values()) {
            result.put(status, 0L);
        }
        database.queryList("SELECT status, COUNT(*) AS total FROM appointments GROUP BY status",
                Database.NO_PARAMETERS, row -> {
                    result.put(AppointmentStatus.valueOf(row.getString("status")), row.getLong("total"));
                    return Boolean.TRUE;
                });
        return result;
    }

    private static void bindShared(PreparedStatement statement, Appointment appointment, int first)
            throws SQLException {
        statement.setLong(first, appointment.getSlot().getId());
        if (appointment.getProposedSlot() == null) {
            statement.setNull(first + 1, java.sql.Types.INTEGER);
        } else {
            statement.setLong(first + 1, appointment.getProposedSlot().getId());
        }
        statement.setString(first + 2, appointment.getPurpose());
        statement.setString(first + 3, appointment.getStatus().name());
        statement.setString(first + 4, appointment.getTeacherNote());
    }

    private Appointment map(ResultSet row) throws SQLException {
        Student student = loadStudent(row.getLong("student_id"));
        Teacher teacher = loadTeacher(row.getLong("teacher_id"));
        TimeSlot slot = loadSlot(row.getLong("slot_id"));
        long proposedId = row.getLong("proposed_slot_id");
        TimeSlot proposed = row.wasNull() ? null : loadSlot(proposedId);
        return new Appointment(row.getLong("id"), student, teacher, slot, proposed, row.getString("purpose"),
                AppointmentStatus.valueOf(row.getString("status")), row.getString("teacher_note"),
                Database.parseTimestamp(row.getString("created_at")),
                Database.parseTimestamp(row.getString("updated_at")));
    }

    private Student loadStudent(long id) {
        // OOP[instanceof and Casting]: the generic User is checked and cast to Student
        return users.findById(id).filter(Student.class::isInstance).map(Student.class::cast)
                .orElseThrow(() -> NotFoundException.of("Student", id));
    }

    private Teacher loadTeacher(long id) {
        return users.findById(id).filter(Teacher.class::isInstance).map(Teacher.class::cast)
                .orElseThrow(() -> NotFoundException.of("Teacher", id));
    }

    private TimeSlot loadSlot(long id) {
        return slots.findById(id).orElseThrow(() -> NotFoundException.of("Slot", id));
    }
}
