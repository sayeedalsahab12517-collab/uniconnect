package com.uniconnect.demo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.uniconnect.exception.IllegalStatusTransitionException;
import com.uniconnect.exception.SlotAlreadyBookedException;
import com.uniconnect.exception.UnauthorizedActionException;
import com.uniconnect.exception.ValidationException;
import com.uniconnect.model.Appointment;
import com.uniconnect.model.AppointmentStatus;
import com.uniconnect.model.Notification;
import com.uniconnect.model.Role;
import com.uniconnect.model.SlotStatus;
import com.uniconnect.model.Student;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.TimeSlot;
import com.uniconnect.service.AppointmentEventPublisher;
import com.uniconnect.service.AppointmentService;
import com.uniconnect.service.NotificationService;
import com.uniconnect.service.UserFactory;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests of the appointment business rules. The test lives in the demo package because it reuses the
 * package-private in-memory repositories, so the REAL AppointmentService runs without a database.
 */
class AppointmentServiceTest {
    private static final Clock NOW = Clock.fixed(Instant.parse("2026-12-07T04:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TOMORROW = LocalDate.of(2026, 12, 8);

    private InMemoryStores.Users users;
    private InMemoryStores.Slots slots;
    private InMemoryStores.Appointments appointments;
    private InMemoryStores.Notifications notifications;
    private AppointmentService service;
    private Teacher akter;
    private Teacher hasan;
    private Student ayesha;
    private Student tanvir;
    private final List<TimeSlot> tomorrowSlots = new ArrayList<>();

    @BeforeEach
    void setUp() {
        users = new InMemoryStores.Users();
        slots = new InMemoryStores.Slots();
        appointments = new InMemoryStores.Appointments();
        notifications = new InMemoryStores.Notifications();
        AppointmentEventPublisher publisher = new AppointmentEventPublisher();
        publisher.subscribe(new NotificationService(notifications, NOW));
        service = new AppointmentService(appointments, slots, users, InMemoryStores.directRunner(), publisher, NOW);
        akter = (Teacher) users.save(UserFactory.create(Role.TEACHER, "Dr. Akter", "akter@uni.edu", "Passw0rd!",
                Map.of("employeeId", "E1", "designation", "Professor", "department", "CSE")));
        hasan = (Teacher) users.save(UserFactory.create(Role.TEACHER, "Mr. Hasan", "hasan@uni.edu", "Passw0rd!",
                Map.of("employeeId", "E2", "designation", "Lecturer", "department", "EEE")));
        ayesha = student("Ayesha", "ayesha@uni.edu", "1");
        tanvir = student("Tanvir", "tanvir@uni.edu", "2");
        for (int hour = 9; hour < 13; hour++) {
            tomorrowSlots.add(slots.save(new TimeSlot(0L, akter.getId(), TOMORROW, LocalTime.of(hour, 0),
                    LocalTime.of(hour, 30))));
        }
    }

    private Student student(String name, String email, String number) {
        return (Student) users.save(UserFactory.create(Role.STUDENT, name, email, "Passw0rd!",
                Map.of("studentId", "252-" + number, "department", "CSE", "semester", "3")));
    }

    private Appointment book(Student who, TimeSlot slot) throws SlotAlreadyBookedException {
        return service.book(who, slot.getId(), "Project discussion");
    }

    @Test
    void bookingAnAvailableSlotCreatesAPendingAppointment() throws SlotAlreadyBookedException {
        Appointment appointment = book(ayesha, tomorrowSlots.get(0));
        assertEquals(AppointmentStatus.PENDING, appointment.getStatus());
        assertEquals(akter.getId(), appointment.getTeacher().getId());
    }

    @Test
    void aBookedSlotCannotBeBookedByAnotherStudent() throws SlotAlreadyBookedException {
        book(ayesha, tomorrowSlots.get(0));
        assertThrows(SlotAlreadyBookedException.class, () -> book(tanvir, tomorrowSlots.get(0)));
    }

    @Test
    void aSlotNeverEndsUpWithTwoApprovedAppointments() throws SlotAlreadyBookedException {
        Appointment first = book(ayesha, tomorrowSlots.get(0));
        service.approve(akter, first.getId());
        assertThrows(SlotAlreadyBookedException.class, () -> book(tanvir, tomorrowSlots.get(0)));
        long approved = appointments.findAll().stream()
                .filter(a -> a.getSlot().getId() == tomorrowSlots.get(0).getId())
                .filter(a -> a.getStatus() == AppointmentStatus.APPROVED).count();
        assertEquals(1, approved);
    }

    @Test
    void bookingInThePastIsRejected() {
        TimeSlot past = slots.save(new TimeSlot(0L, akter.getId(), LocalDate.of(2026, 12, 6), LocalTime.of(9, 0),
                LocalTime.of(9, 30)));
        assertThrows(ValidationException.class, () -> book(ayesha, past));
    }

    @Test
    void aStudentCanHoldAtMostThreeActiveAppointmentsPerDay() throws SlotAlreadyBookedException {
        book(ayesha, tomorrowSlots.get(0));
        book(ayesha, tomorrowSlots.get(1));
        book(ayesha, tomorrowSlots.get(2));
        assertThrows(ValidationException.class, () -> book(ayesha, tomorrowSlots.get(3)));
    }

    @Test
    void cancelledAppointmentsDoNotCountTowardsTheDailyLimit() throws SlotAlreadyBookedException {
        Appointment first = book(ayesha, tomorrowSlots.get(0));
        book(ayesha, tomorrowSlots.get(1));
        book(ayesha, tomorrowSlots.get(2));
        service.cancel(ayesha, first.getId());
        assertEquals(AppointmentStatus.PENDING, book(ayesha, tomorrowSlots.get(3)).getStatus());
    }

    @Test
    void onlyAStudentCanBook() {
        assertThrows(UnauthorizedActionException.class, () -> service.book(akter, tomorrowSlots.get(0).getId(), "x"));
    }

    @Test
    void onlyTheOwningTeacherCanDecide() throws SlotAlreadyBookedException {
        Appointment appointment = book(ayesha, tomorrowSlots.get(0));
        assertThrows(UnauthorizedActionException.class, () -> service.approve(hasan, appointment.getId()));
        assertThrows(UnauthorizedActionException.class, () -> service.reject(hasan, appointment.getId(), "no"));
        assertThrows(UnauthorizedActionException.class, () -> service.approve(ayesha, appointment.getId()));
    }

    @Test
    void onlyTheOwningStudentCanCancel() throws SlotAlreadyBookedException {
        Appointment appointment = book(ayesha, tomorrowSlots.get(0));
        assertThrows(UnauthorizedActionException.class, () -> service.cancel(tanvir, appointment.getId()));
        assertThrows(UnauthorizedActionException.class, () -> service.cancel(akter, appointment.getId()));
        assertEquals(AppointmentStatus.CANCELLED, service.cancel(ayesha, appointment.getId()).getStatus());
    }

    @Test
    void rejectedAppointmentCannotBeApproved() throws SlotAlreadyBookedException {
        Appointment appointment = book(ayesha, tomorrowSlots.get(0));
        service.reject(akter, appointment.getId(), "I am travelling that day");
        assertThrows(IllegalStatusTransitionException.class, () -> service.approve(akter, appointment.getId()));
    }

    @Test
    void rejectingNeedsANote() throws SlotAlreadyBookedException {
        Appointment appointment = book(ayesha, tomorrowSlots.get(0));
        assertThrows(ValidationException.class, () -> service.reject(akter, appointment.getId(), " "));
    }

    @Test
    void cancelledAppointmentCannotBeCancelledAgain() throws SlotAlreadyBookedException {
        Appointment appointment = book(ayesha, tomorrowSlots.get(0));
        service.cancel(ayesha, appointment.getId());
        assertThrows(IllegalStatusTransitionException.class, () -> service.cancel(ayesha, appointment.getId()));
    }

    @Test
    void rejectedAppointmentFreesTheSlotForOthers() throws SlotAlreadyBookedException {
        Appointment appointment = book(ayesha, tomorrowSlots.get(0));
        service.reject(akter, appointment.getId(), "Busy");
        assertEquals(AppointmentStatus.PENDING, book(tanvir, tomorrowSlots.get(0)).getStatus());
    }

    @Test
    void teacherCanProposeANewTimeAndTheStudentCanAcceptIt() throws SlotAlreadyBookedException {
        Appointment appointment = book(ayesha, tomorrowSlots.get(0));
        service.propose(akter, appointment.getId(), tomorrowSlots.get(1).getId(), "How about 10:00?");
        Appointment accepted = service.acceptProposal(ayesha, appointment.getId());
        assertEquals(AppointmentStatus.APPROVED, accepted.getStatus());
        assertEquals(tomorrowSlots.get(1).getId(), accepted.getSlot().getId());
    }

    @Test
    void studentCanDeclineAProposal() throws SlotAlreadyBookedException {
        Appointment appointment = book(ayesha, tomorrowSlots.get(0));
        service.propose(akter, appointment.getId(), tomorrowSlots.get(1).getId(), "Later?");
        assertEquals(AppointmentStatus.CANCELLED, service.declineProposal(ayesha, appointment.getId()).getStatus());
    }

    @Test
    void everyStatusChangeNotifiesTheOtherParty() throws SlotAlreadyBookedException {
        Appointment appointment = book(ayesha, tomorrowSlots.get(0));
        assertEquals(1, notifications.findByRecipient(akter.getId()).size());
        service.approve(akter, appointment.getId());
        assertEquals(1, notifications.findByRecipient(ayesha.getId()).size());
        service.cancel(ayesha, appointment.getId());
        assertEquals(2, notifications.findByRecipient(akter.getId()).size());
    }

    @Test
    void notificationsAreRenderedPolymorphically() throws SlotAlreadyBookedException {
        book(ayesha, tomorrowSlots.get(0));
        List<Notification> list = notifications.findByRecipient(akter.getId());
        assertFalse(list.get(0).render().isBlank());
    }

    @Test
    void onlyTheTwoPartiesCanReadAnAppointment() throws SlotAlreadyBookedException {
        Appointment appointment = book(ayesha, tomorrowSlots.get(0));
        assertEquals(appointment.getId(), service.get(akter, appointment.getId()).getId());
        assertThrows(UnauthorizedActionException.class, () -> service.get(tanvir, appointment.getId()));
    }

    @Test
    void approvedAppointmentsInThePastBecomeCompleted() throws SlotAlreadyBookedException {
        Appointment appointment = book(ayesha, tomorrowSlots.get(0));
        service.approve(akter, appointment.getId());
        AppointmentService later = new AppointmentService(appointments, slots, users,
                InMemoryStores.directRunner(), new AppointmentEventPublisher(),
                Clock.fixed(Instant.parse("2026-12-20T04:00:00Z"), ZoneOffset.UTC));
        assertEquals(1, later.completePastAppointments());
        assertEquals(AppointmentStatus.COMPLETED, appointments.findById(appointment.getId()).orElseThrow().getStatus());
    }

    @Test
    void csvExportContainsTheHeaderAndOnlyMyRows() throws SlotAlreadyBookedException {
        book(ayesha, tomorrowSlots.get(0));
        book(tanvir, tomorrowSlots.get(1));
        String[] lines = service.exportCsv(ayesha).strip().split("\\R");
        assertEquals("id,student,teacher,date,start,end,purpose,status,teacherNote", lines[0]);
        assertEquals(2, lines.length);
        assertTrue(lines[1].contains("Ayesha"));
    }

    @Test
    void twoThreadsBookingTheSameSlotGiveExactlyOneWinner() throws InterruptedException {
        int threads = 8;
        List<Student> students = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            students.add(student("Student" + i, "s" + i + "@uni.edu", "9" + i));
        }
        TimeSlot target = tomorrowSlots.get(0);
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch go = new CountDownLatch(1);
        AtomicInteger winners = new AtomicInteger();
        AtomicInteger losers = new AtomicInteger();
        for (Student who : students) {
            pool.execute(() -> {
                ready.countDown();
                try {
                    go.await();
                    book(who, target);
                    winners.incrementAndGet();
                } catch (SlotAlreadyBookedException e) {
                    losers.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        ready.await();
        go.countDown();
        pool.shutdown();
        assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        assertEquals(1, winners.get());
        assertEquals(threads - 1, losers.get());
        assertEquals(SlotStatus.BOOKED, slots.findById(target.getId()).orElseThrow().getStatus());
    }
}
