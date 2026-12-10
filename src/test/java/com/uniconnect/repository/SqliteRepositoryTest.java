package com.uniconnect.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uniconnect.exception.SlotAlreadyBookedException;
import com.uniconnect.model.Appointment;
import com.uniconnect.model.AppointmentStatus;
import com.uniconnect.model.Role;
import com.uniconnect.model.SlotStatus;
import com.uniconnect.model.Student;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.TimeSlot;
import com.uniconnect.model.User;
import com.uniconnect.service.UserFactory;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Runs the real JDBC repositories against a temporary SQLite file (needs the sqlite-jdbc driver from the pom). */
class SqliteRepositoryTest {
    private static final LocalDate DAY = LocalDate.of(2026, 12, 8);

    @TempDir
    Path folder;

    private Database database;
    private JdbcUserRepository users;
    private JdbcTimeSlotRepository slots;
    private JdbcAppointmentRepository appointments;
    private Teacher teacher;
    private Student studentOne;
    private Student studentTwo;

    @BeforeEach
    void setUp() {
        database = new Database(folder.resolve("test.db").toString());
        users = new JdbcUserRepository(database);
        slots = new JdbcTimeSlotRepository(database);
        appointments = new JdbcAppointmentRepository(database, users, slots);
        teacher = (Teacher) users.save(UserFactory.create(Role.TEACHER, "Dr. Akter", "akter@uni.edu", "Passw0rd!",
                Map.of("employeeId", "E1", "designation", "Professor", "department", "CSE")));
        studentOne = (Student) users.save(UserFactory.create(Role.STUDENT, "Ayesha", "ayesha@uni.edu", "Passw0rd!",
                Map.of("studentId", "252-1", "department", "CSE", "semester", "3")));
        studentTwo = (Student) users.save(UserFactory.create(Role.STUDENT, "Tanvir", "tanvir@uni.edu", "Passw0rd!",
                Map.of("studentId", "252-2", "department", "CSE", "semester", "5")));
    }

    private Appointment newAppointment(Student student, TimeSlot slot) {
        return new Appointment(0L, student, teacher, slot, "Project", LocalDateTime.of(2026, 12, 7, 9, 0));
    }

    @Test
    void schemaIsCreatedAutomaticallyAndTheDatabaseStartsEmpty() {
        Database fresh = new Database(folder.resolve("fresh.db").toString());
        assertTrue(fresh.isEmpty());
    }

    @Test
    void savedUserCanBeFoundByEmailWithItsSubclass() {
        User found = users.findByEmail("akter@uni.edu").orElseThrow();
        assertTrue(found instanceof Teacher);
        assertEquals("Dr. Akter", found.getName());
        assertTrue(found.matchesPassword("Passw0rd!"));
    }

    @Test
    void userIdsAreGeneratedByTheDatabase() {
        assertTrue(teacher.getId() > 0);
        assertTrue(studentTwo.getId() > studentOne.getId());
    }

    @Test
    void duplicateEmailIsRejected() {
        User duplicate = UserFactory.create(Role.STUDENT, "Other", "ayesha@uni.edu", "Passw0rd!",
                Map.of("studentId", "252-9", "department", "CSE", "semester", "1"));
        assertThrows(RuntimeException.class, () -> users.save(duplicate));
    }

    @Test
    void countsUsersByRole() {
        assertEquals(2, users.countByRole(Role.STUDENT));
        assertEquals(1, users.countByRole(Role.TEACHER));
    }

    @Test
    void slotsAreSavedAndFoundPerTeacher() {
        slots.save(new TimeSlot(0L, teacher.getId(), DAY, LocalTime.of(9, 0), LocalTime.of(9, 30)));
        slots.save(new TimeSlot(0L, teacher.getId(), DAY, LocalTime.of(10, 0), LocalTime.of(10, 30)));
        assertEquals(2, slots.findByTeacher(teacher.getId()).size());
        assertEquals(2, slots.countAvailableFrom(teacher.getId(), DAY));
    }

    @Test
    void bookingInsertsAnAppointment() throws SlotAlreadyBookedException {
        TimeSlot slot = slots.save(new TimeSlot(0L, teacher.getId(), DAY, LocalTime.of(9, 0), LocalTime.of(9, 30)));
        Appointment saved = appointments.insertBooking(newAppointment(studentOne, slot));
        assertTrue(saved.getId() > 0);
        assertEquals(1, appointments.findByStudent(studentOne.getId()).size());
        assertEquals(1, appointments.findByTeacher(teacher.getId()).size());
    }

    @Test
    void databaseConstraintRejectsASecondActiveAppointmentOnTheSameSlot() throws SlotAlreadyBookedException {
        TimeSlot slot = slots.save(new TimeSlot(0L, teacher.getId(), DAY, LocalTime.of(9, 0), LocalTime.of(9, 30)));
        appointments.insertBooking(newAppointment(studentOne, slot));
        assertThrows(SlotAlreadyBookedException.class,
                () -> appointments.insertBooking(newAppointment(studentTwo, slot)));
    }

    @Test
    void cancelledAppointmentFreesTheSlotInTheDatabase() throws SlotAlreadyBookedException {
        TimeSlot slot = slots.save(new TimeSlot(0L, teacher.getId(), DAY, LocalTime.of(9, 0), LocalTime.of(9, 30)));
        Appointment first = appointments.insertBooking(newAppointment(studentOne, slot));
        first.cancel(LocalDateTime.of(2026, 12, 7, 10, 0));
        appointments.updateBooking(first);
        assertFalse(appointments.slotHasActiveAppointment(slot.getId()));
        appointments.insertBooking(newAppointment(studentTwo, slot));
        assertTrue(appointments.slotHasActiveAppointment(slot.getId()));
    }

    @Test
    void statusCountsAndDailyCountsComeFromSql() throws SlotAlreadyBookedException {
        TimeSlot one = slots.save(new TimeSlot(0L, teacher.getId(), DAY, LocalTime.of(9, 0), LocalTime.of(9, 30)));
        TimeSlot two = slots.save(new TimeSlot(0L, teacher.getId(), DAY, LocalTime.of(10, 0), LocalTime.of(10, 30)));
        appointments.insertBooking(newAppointment(studentOne, one));
        appointments.insertBooking(newAppointment(studentOne, two));
        assertEquals(2, appointments.countActiveForStudentOn(studentOne.getId(), DAY));
        assertEquals(2L, appointments.countByStatus().get(AppointmentStatus.PENDING).longValue());
    }

    @Test
    void slotStatusCanBeUpdated() {
        TimeSlot slot = slots.save(new TimeSlot(0L, teacher.getId(), DAY, LocalTime.of(9, 0), LocalTime.of(9, 30)));
        slots.updateStatus(slot.getId(), SlotStatus.BLOCKED);
        assertEquals(SlotStatus.BLOCKED, slots.findById(slot.getId()).orElseThrow().getStatus());
    }
}
