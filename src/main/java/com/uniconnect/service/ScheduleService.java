package com.uniconnect.service;

import com.uniconnect.exception.ConflictException;
import com.uniconnect.exception.NotFoundException;
import com.uniconnect.exception.UnauthorizedActionException;
import com.uniconnect.exception.ValidationException;
import com.uniconnect.model.Schedule;
import com.uniconnect.model.SlotStatus;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.TimeRange;
import com.uniconnect.model.TimeSlot;
import com.uniconnect.model.User;
import com.uniconnect.repository.AppointmentRepository;
import com.uniconnect.repository.ScheduleRepository;
import com.uniconnect.repository.TimeSlotRepository;
import com.uniconnect.util.Validator;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Teachers manage their consultation slots and their class timetable.
 */
public class ScheduleService {
    private final TimeSlotRepository slots;
    private final ScheduleRepository schedules;
    private final AppointmentRepository appointments;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param slots        slot storage
     * @param schedules    class schedule storage
     * @param appointments appointment storage (to protect booked slots)
     * @param clock        the time source
     */
    public ScheduleService(TimeSlotRepository slots, ScheduleRepository schedules, AppointmentRepository appointments,
                           Clock clock) {
        this.slots = slots;
        this.schedules = schedules;
        this.appointments = appointments;
        this.clock = clock;
    }

    /**
     * Lists all consultation slots of the signed-in teacher.
     *
     * @param actor the signed-in teacher
     * @return the slots, oldest first
     */
    public List<TimeSlot> listSlots(User actor) {
        return slots.findByTeacher(Guard.teacher(actor).getId());
    }

    /**
     * Adds a consultation slot.
     *
     * @param actor the signed-in teacher
     * @param date  the day
     * @param start start time
     * @param end   end time
     * @return the saved slot
     */
    public TimeSlot addSlot(User actor, LocalDate date, LocalTime start, LocalTime end) {
        Teacher teacher = Guard.teacher(actor);
        TimeSlot slot = new TimeSlot(0L, teacher.getId(), date, start, end);
        checkSlot(slot, 0L);
        return slots.save(slot);
    }

    /**
     * Changes a slot's time or blocks and unblocks it. Booked slots cannot be changed.
     *
     * @param actor  the signed-in teacher
     * @param slotId the slot
     * @param date   new day
     * @param start  new start
     * @param end    new end
     * @param status {@code AVAILABLE} or {@code BLOCKED}; {@code null} keeps the current one
     * @return the saved slot
     */
    public TimeSlot updateSlot(User actor, long slotId, LocalDate date, LocalTime start, LocalTime end,
                               SlotStatus status) {
        TimeSlot existing = ownedSlot(actor, slotId);
        if (existing.getStatus() == SlotStatus.BOOKED || appointments.slotHasActiveAppointment(slotId)) {
            throw new ConflictException("This slot is booked. Cancel or answer the appointment first.");
        }
        SlotStatus wanted = status == null ? existing.getStatus() : status;
        if (wanted == SlotStatus.BOOKED) {
            throw ValidationException.forField("status", "A slot becomes booked only through an appointment.");
        }
        TimeSlot changed = new TimeSlot(slotId, existing.getTeacherId(), date, start, end, wanted);
        checkSlot(changed, slotId);
        return slots.save(changed);
    }

    /**
     * Deletes a slot that has no active appointment.
     *
     * @param actor  the signed-in teacher
     * @param slotId the slot
     */
    public void deleteSlot(User actor, long slotId) {
        TimeSlot existing = ownedSlot(actor, slotId);
        if (existing.getStatus() == SlotStatus.BOOKED || appointments.slotHasActiveAppointment(slotId)) {
            throw new ConflictException("This slot is booked. Cancel or answer the appointment first.");
        }
        slots.deleteById(slotId);
    }

    /**
     * Lists the class timetable of the signed-in teacher.
     *
     * @param actor the signed-in teacher
     * @return the entries by weekday and time
     */
    public List<Schedule> listSchedule(User actor) {
        return schedules.findByTeacher(Guard.teacher(actor).getId());
    }

    /**
     * Adds a class timetable entry.
     *
     * @param actor      the signed-in teacher
     * @param day        weekday
     * @param start      start time
     * @param end        end time
     * @param courseCode course code
     * @param room       room name
     * @return the saved entry
     */
    public Schedule addScheduleEntry(User actor, DayOfWeek day, LocalTime start, LocalTime end, String courseCode,
                                     String room) {
        Teacher teacher = Guard.teacher(actor);
        return saveEntry(teacher, 0L, day, start, end, courseCode, room);
    }

    /**
     * Changes a class timetable entry.
     *
     * @param actor      the signed-in teacher
     * @param entryId    the entry
     * @param day        weekday
     * @param start      start time
     * @param end        end time
     * @param courseCode course code
     * @param room       room name
     * @return the saved entry
     */
    public Schedule updateScheduleEntry(User actor, long entryId, DayOfWeek day, LocalTime start, LocalTime end,
                                        String courseCode, String room) {
        Teacher teacher = Guard.teacher(actor);
        ownedEntry(teacher, entryId);
        return saveEntry(teacher, entryId, day, start, end, courseCode, room);
    }

    /**
     * Deletes a class timetable entry.
     *
     * @param actor   the signed-in teacher
     * @param entryId the entry
     */
    public void deleteScheduleEntry(User actor, long entryId) {
        Teacher teacher = Guard.teacher(actor);
        ownedEntry(teacher, entryId);
        schedules.deleteById(entryId);
    }

    private Schedule saveEntry(Teacher teacher, long entryId, DayOfWeek day, LocalTime start, LocalTime end,
                               String courseCode, String room) {
        Validator.timeRange(start, end);
        TimeRange range = new TimeRange(start, end);
        // OOP[Lambdas and Streams]: anyMatch with a lambda looks for an overlapping class on the same weekday
        boolean clash = schedules.findByTeacher(teacher.getId()).stream()
                .filter(entry -> entry.getId() != entryId)
                .filter(entry -> entry.getDayOfWeek() == day)
                .anyMatch(entry -> entry.getTimeRange().overlaps(range));
        if (clash) {
            throw new ConflictException("Another class already uses part of that time.");
        }
        Schedule entry = new Schedule(entryId, teacher.getId(), day, range,
                Validator.requireText("courseCode", courseCode, 20).toUpperCase(),
                Validator.requireText("room", room, 40));
        return schedules.save(entry);
    }

    private void checkSlot(TimeSlot slot, long ownId) {
        Validator.timeRange(slot.getStart(), slot.getEnd());
        if (slot.isInPast(clock)) {
            throw ValidationException.forField("date", "Slots must be in the future.");
        }
        boolean clash = slots.findByTeacherBetween(slot.getTeacherId(), slot.getDate(), slot.getDate()).stream()
                .filter(other -> other.getId() != ownId)
                .anyMatch(slot::overlaps);
        if (clash) {
            throw new ConflictException("You already have a slot that overlaps that time.");
        }
    }

    private TimeSlot ownedSlot(User actor, long slotId) {
        Teacher teacher = Guard.teacher(actor);
        TimeSlot slot = slots.findById(slotId).orElseThrow(() -> NotFoundException.of("Slot", slotId));
        if (slot.getTeacherId() != teacher.getId()) {
            throw new UnauthorizedActionException("You can only change your own slots.");
        }
        return slot;
    }

    private void ownedEntry(Teacher teacher, long entryId) {
        Schedule entry = schedules.findById(entryId).orElseThrow(() -> NotFoundException.of("Schedule entry", entryId));
        if (entry.getTeacherId() != teacher.getId()) {
            throw new UnauthorizedActionException("You can only change your own class schedule.");
        }
    }
}
