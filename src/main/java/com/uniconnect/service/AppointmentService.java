package com.uniconnect.service;

// OOP[Packages and Imports]: this class lives in package com.uniconnect.service and imports the model, repository, exception and util types it needs by name (no wildcards)
import com.uniconnect.exception.IllegalStatusTransitionException;
import com.uniconnect.exception.NotFoundException;
import com.uniconnect.exception.SlotAlreadyBookedException;
import com.uniconnect.exception.UnauthorizedActionException;
import com.uniconnect.exception.ValidationException;
import com.uniconnect.interfaces.TransactionRunner;
import com.uniconnect.model.Appointment;
import com.uniconnect.model.AppointmentEvent;
import com.uniconnect.model.AppointmentStatus;
import com.uniconnect.model.SlotStatus;
import com.uniconnect.model.Student;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.TimeSlot;
import com.uniconnect.model.User;
import com.uniconnect.repository.AppointmentRepository;
import com.uniconnect.repository.TimeSlotRepository;
import com.uniconnect.repository.UserRepository;
import com.uniconnect.util.Constants;
import com.uniconnect.util.DateTimeUtil;
import com.uniconnect.util.Validator;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

/**
 * The heart of the system: booking, deciding and cancelling appointments.
 * <p>
 * Rules enforced here (not in the web layer): no double booking, no booking in the past, a daily limit per
 * student, only the owner may act, every change notifies the other party and illegal status changes are rejected.
 * A slot is reserved (status BOOKED) as soon as a student requests it, so a second student gets a conflict.
 */
public class AppointmentService {
    private static final String[] CSV_HEADER = {"id", "student", "teacher", "date", "start", "end", "purpose",
        "status", "teacherNote"};

    private final AppointmentRepository appointments;
    private final TimeSlotRepository slots;
    private final UserRepository users;
    private final TransactionRunner transactions;
    private final AppointmentEventPublisher publisher;
    private final Clock clock;
    // OOP[Multithreading]: one lock makes every booking decision run one thread at a time
    private final ReentrantLock bookingLock = new ReentrantLock();

    /**
     * Creates the service.
     *
     * @param appointments appointment storage
     * @param slots        slot storage
     * @param users        user storage
     * @param transactions runs several writes as one transaction
     * @param publisher    the observer subject that tells listeners about changes
     * @param clock        the time source
     */
    // OOP[SOLID]: DIP - high-level booking rules depend on interfaces; JDBC classes are injected from outside
    public AppointmentService(AppointmentRepository appointments, TimeSlotRepository slots, UserRepository users,
                              TransactionRunner transactions, AppointmentEventPublisher publisher, Clock clock) {
        this.appointments = appointments;
        this.slots = slots;
        this.users = users;
        this.transactions = transactions;
        this.publisher = publisher;
        this.clock = clock;
    }

    /**
     * A student requests an appointment on an available slot.
     *
     * @param actor   the signed-in student
     * @param slotId  the wanted slot
     * @param purpose why the student wants to meet
     * @return the new PENDING appointment
     * @throws SlotAlreadyBookedException when somebody else holds the slot
     */
    public Appointment book(User actor, long slotId, String purpose) throws SlotAlreadyBookedException {
        Student student = Guard.student(actor);
        String cleanPurpose = Validator.requireText("purpose", purpose, Constants.MAX_SHORT_TEXT_LENGTH);
        Appointment created = locked(() -> transactions.inTransaction(() -> bookInside(student, slotId, cleanPurpose)));
        publish(AppointmentEvent.Type.REQUESTED, created, student.getId());
        return created;
    }

    /**
     * The owning teacher approves a pending request.
     *
     * @param actor         the signed-in teacher
     * @param appointmentId the request
     * @return the APPROVED appointment
     * @throws SlotAlreadyBookedException when the slot is no longer held by this request
     */
    public Appointment approve(User actor, long appointmentId) throws SlotAlreadyBookedException {
        Teacher teacher = Guard.teacher(actor);
        Appointment result = locked(() -> transactions.inTransaction(() -> {
            Appointment appointment = ownedByTeacher(teacher, appointmentId);
            requireFutureSlot(appointment.getSlot());
            appointment.approve(now());
            appointments.updateBooking(appointment);
            return appointment;
        }));
        publish(AppointmentEvent.Type.APPROVED, result, teacher.getId());
        return result;
    }

    /**
     * The owning teacher rejects a pending request and frees the slot.
     *
     * @param actor         the signed-in teacher
     * @param appointmentId the request
     * @param note          the reason, required
     * @return the REJECTED appointment
     */
    public Appointment reject(User actor, long appointmentId, String note) {
        Teacher teacher = Guard.teacher(actor);
        Appointment result;
        try {
            result = locked(() -> transactions.inTransaction(() -> {
                Appointment appointment = ownedByTeacher(teacher, appointmentId);
                appointment.reject(note, now());
                appointments.updateBooking(appointment);
                releaseSlot(appointment.getSlot());
                return appointment;
            }));
        } catch (SlotAlreadyBookedException e) {
            throw new IllegalStateException("Rejecting never takes a slot", e);
        }
        publish(AppointmentEvent.Type.REJECTED, result, teacher.getId());
        return result;
    }

    /**
     * The owning teacher offers a different slot. The new slot is reserved for the student.
     *
     * @param actor         the signed-in teacher
     * @param appointmentId the request
     * @param newSlotId     one of the teacher's available slots
     * @param note          an optional message to the student
     * @return the appointment with status RESCHEDULE_PROPOSED
     * @throws SlotAlreadyBookedException when the proposed slot is not available
     */
    public Appointment propose(User actor, long appointmentId, long newSlotId, String note)
            throws SlotAlreadyBookedException {
        Teacher teacher = Guard.teacher(actor);
        String cleanNote = Validator.optionalText("note", note, Constants.MAX_SHORT_TEXT_LENGTH);
        Appointment result = locked(() -> transactions.inTransaction(() -> {
            Appointment appointment = ownedByTeacher(teacher, appointmentId);
            if (appointment.getStatus() != AppointmentStatus.PENDING) {
                throw new IllegalStatusTransitionException(appointment.getStatus(),
                        AppointmentStatus.RESCHEDULE_PROPOSED);
            }
            TimeSlot proposed = slots.findById(newSlotId).orElseThrow(() -> NotFoundException.of("Slot", newSlotId));
            requireFutureSlot(proposed);
            proposed.markBooked();
            appointment.propose(proposed, cleanNote, now());
            slots.updateStatus(proposed.getId(), SlotStatus.BOOKED);
            appointments.updateBooking(appointment);
            return appointment;
        }));
        publish(AppointmentEvent.Type.RESCHEDULE_PROPOSED, result, teacher.getId());
        return result;
    }

    /**
     * The owning student accepts the proposed time. The booking moves to the new slot.
     *
     * @param actor         the signed-in student
     * @param appointmentId the appointment
     * @return the APPROVED appointment
     */
    public Appointment acceptProposal(User actor, long appointmentId) {
        Student student = Guard.student(actor);
        Appointment result;
        try {
            result = locked(() -> transactions.inTransaction(() -> {
                Appointment appointment = ownedByStudent(student, appointmentId);
                TimeSlot oldSlot = appointment.getSlot();
                appointment.acceptProposal(now());
                releaseSlot(oldSlot);
                appointments.updateBooking(appointment);
                return appointment;
            }));
        } catch (SlotAlreadyBookedException e) {
            throw new IllegalStateException("The proposed slot was reserved for this student", e);
        }
        publish(AppointmentEvent.Type.PROPOSAL_ACCEPTED, result, student.getId());
        return result;
    }

    /**
     * The owning student declines the proposed time. The appointment is cancelled and both slots are freed.
     *
     * @param actor         the signed-in student
     * @param appointmentId the appointment
     * @return the CANCELLED appointment
     */
    public Appointment declineProposal(User actor, long appointmentId) {
        Student student = Guard.student(actor);
        Appointment result = cancelWith(student, appointmentId, true);
        publish(AppointmentEvent.Type.PROPOSAL_DECLINED, result, student.getId());
        return result;
    }

    /**
     * The owning student cancels a pending, approved or proposed appointment.
     *
     * @param actor         the signed-in student
     * @param appointmentId the appointment
     * @return the CANCELLED appointment
     */
    public Appointment cancel(User actor, long appointmentId) {
        Student student = Guard.student(actor);
        Appointment result = cancelWith(student, appointmentId, false);
        publish(AppointmentEvent.Type.CANCELLED, result, student.getId());
        return result;
    }

    /**
     * Marks every approved appointment whose slot has ended as COMPLETED. Called by the background task.
     *
     * @return how many appointments were completed
     */
    public int completePastAppointments() {
        int completed = 0;
        for (Appointment appointment : appointments.findApprovedEndedBefore(now())) {
            appointment.complete(now());
            try {
                appointments.updateBooking(appointment);
            } catch (SlotAlreadyBookedException e) {
                throw new IllegalStateException("Completing never changes the slot", e);
            }
            publish(AppointmentEvent.Type.COMPLETED, appointment, 0L);
            completed++;
        }
        return completed;
    }

    /**
     * Lists the appointments the user may see, newest first.
     *
     * @param actor  the signed-in user
     * @param status optional status filter, {@code null} for all
     * @return the appointments
     */
    public List<Appointment> listFor(User actor, AppointmentStatus status) {
        List<Appointment> base = switch (actor.getRole()) {
            case STUDENT -> appointments.findByStudent(actor.getId());
            case TEACHER -> appointments.findByTeacher(actor.getId());
            case ADMIN -> appointments.findAll();
        };
        // OOP[Lambdas and Streams]: filter by status and sort with the Comparator defined on Appointment
        return base.stream().filter(a -> status == null || a.getStatus() == status)
                .sorted(Appointment.NEWEST_FIRST).collect(Collectors.toList());
    }

    /**
     * Loads one appointment if the user is allowed to see it.
     *
     * @param actor         the signed-in user
     * @param appointmentId the appointment
     * @return the appointment
     */
    public Appointment get(User actor, long appointmentId) {
        Appointment appointment = require(appointmentId);
        boolean owner = appointment.getStudent().getId() == actor.getId()
                || appointment.getTeacher().getId() == actor.getId();
        if (!owner && actor.getRole() != com.uniconnect.model.Role.ADMIN) {
            throw new UnauthorizedActionException("You cannot view this appointment.");
        }
        return appointment;
    }

    /**
     * Builds the appointment history report as CSV text.
     *
     * @param actor the signed-in student or teacher
     * @return the CSV text with a header line
     */
    public String exportCsv(User actor) {
        StringWriter text = new StringWriter();
        try {
            writeCsv(actor, text);
        } catch (IOException e) {
            throw new IllegalStateException("Writing to memory cannot fail", e);
        }
        return text.toString();
    }

    /**
     * Writes the appointment history report to a file.
     *
     * @param actor the signed-in student or teacher
     * @param file  the target file
     * @throws IOException when the file cannot be written
     */
    public void exportCsvToFile(User actor, Path file) throws IOException {
        // OOP[File IO]: try-with-resources closes the file writer even when writing fails
        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writeCsv(actor, writer);
        }
    }

    /**
     * Writes the appointment history report as CSV to any writer (a file, an HTTP response, memory).
     *
     * @param actor the signed-in student or teacher
     * @param out   the target writer; the caller closes it
     * @throws IOException when writing fails
     */
    public void writeCsv(User actor, Writer out) throws IOException {
        if (actor.getRole() == com.uniconnect.model.Role.ADMIN) {
            throw new UnauthorizedActionException("Only students and teachers can export their history.");
        }
        out.write(String.join(",", CSV_HEADER));
        out.write("\r\n");
        for (Appointment a : listFor(actor, null)) {
            TimeSlot slot = a.getSlot();
            out.write(String.join(",", csv(String.valueOf(a.getId())), csv(a.getStudent().getName()),
                    csv(a.getTeacher().getName()), csv(slot.getDate().toString()), csv(slot.getStart().toString()),
                    csv(slot.getEnd().toString()), csv(a.getPurpose()), csv(a.getStatus().name()),
                    csv(a.getTeacherNote() == null ? "" : a.getTeacherNote())));
            out.write("\r\n");
        }
        out.flush();
    }

    private Appointment bookInside(Student student, long slotId, String purpose) throws SlotAlreadyBookedException {
        TimeSlot slot = slots.findById(slotId).orElseThrow(() -> NotFoundException.of("Slot", slotId));
        if (slot.isInPast(clock)) {
            throw ValidationException.forField("slotId", "You cannot book a slot in the past.");
        }
        long activeThatDay = appointments.countActiveForStudentOn(student.getId(), slot.getDate());
        if (activeThatDay >= Constants.MAX_ACTIVE_APPOINTMENTS_PER_DAY) {
            throw new ValidationException("You can have at most " + Constants.MAX_ACTIVE_APPOINTMENTS_PER_DAY
                    + " pending or approved appointments per day.");
        }
        Teacher teacher = users.findById(slot.getTeacherId()).filter(Teacher.class::isInstance)
                .map(Teacher.class::cast).orElseThrow(() -> NotFoundException.of("Teacher", slot.getTeacherId()));
        slot.markBooked();
        Appointment appointment = new Appointment(0L, student, teacher, slot, purpose, now());
        appointments.insertBooking(appointment);
        slots.updateStatus(slot.getId(), SlotStatus.BOOKED);
        return appointment;
    }

    private Appointment cancelWith(Student student, long appointmentId, boolean decliningProposal) {
        try {
            return locked(() -> transactions.inTransaction(() -> {
                Appointment appointment = ownedByStudent(student, appointmentId);
                TimeSlot proposed = appointment.getProposedSlot();
                if (decliningProposal) {
                    appointment.declineProposal(now());
                } else {
                    appointment.cancel(now());
                }
                appointments.updateBooking(appointment);
                releaseSlot(appointment.getSlot());
                if (proposed != null) {
                    releaseSlot(proposed);
                }
                return appointment;
            }));
        } catch (SlotAlreadyBookedException e) {
            throw new IllegalStateException("Cancelling never takes a slot", e);
        }
    }

    private void releaseSlot(TimeSlot slot) {
        slot.release();
        slots.updateStatus(slot.getId(), SlotStatus.AVAILABLE);
    }

    private void requireFutureSlot(TimeSlot slot) {
        if (slot.isInPast(clock)) {
            throw ValidationException.forField("slotId", "That time is already in the past.");
        }
    }

    private Appointment ownedByTeacher(Teacher teacher, long appointmentId) {
        Appointment appointment = require(appointmentId);
        if (appointment.getTeacher().getId() != teacher.getId()) {
            throw new UnauthorizedActionException("Only the teacher who received this request can decide on it.");
        }
        return appointment;
    }

    private Appointment ownedByStudent(Student student, long appointmentId) {
        Appointment appointment = require(appointmentId);
        if (appointment.getStudent().getId() != student.getId()) {
            throw new UnauthorizedActionException("Only the student who made this request can change it.");
        }
        return appointment;
    }

    private Appointment require(long appointmentId) {
        return appointments.findById(appointmentId)
                .orElseThrow(() -> NotFoundException.of("Appointment", appointmentId));
    }

    private void publish(AppointmentEvent.Type type, Appointment appointment, long actorId) {
        publisher.publish(AppointmentEvent.of(type, appointment, actorId, now()));
    }

    private LocalDateTime now() {
        return DateTimeUtil.now(clock);
    }

    /**
     * Work that may throw the checked {@link SlotAlreadyBookedException}.
     *
     * @param <T> result type
     */
    // OOP[Nested Classes]: private nested functional interface so the lock helper can run lambdas that throw
    @FunctionalInterface
    private interface BookingWork<T> {
        T run() throws SlotAlreadyBookedException;
    }

    // OOP[Multithreading]: lock()/unlock() in try/finally guarantees the lock is always released
    private <T> T locked(BookingWork<T> work) throws SlotAlreadyBookedException {
        bookingLock.lock();
        try {
            return work.run();
        } finally {
            bookingLock.unlock();
        }
    }

    private static String csv(String value) {
        String safe = value == null ? "" : value;
        // Cells starting with these characters could be run as formulas by spreadsheet programs
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) {
            safe = "'" + safe;
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
