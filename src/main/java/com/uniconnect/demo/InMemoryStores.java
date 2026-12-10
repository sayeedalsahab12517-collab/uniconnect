package com.uniconnect.demo;

import com.uniconnect.exception.SlotAlreadyBookedException;
import com.uniconnect.interfaces.Identifiable;
import com.uniconnect.interfaces.Repository;
import com.uniconnect.interfaces.TransactionRunner;
import com.uniconnect.interfaces.TransactionWork;
import com.uniconnect.model.Appointment;
import com.uniconnect.model.AppointmentStatus;
import com.uniconnect.model.Notification;
import com.uniconnect.model.Role;
import com.uniconnect.model.SlotStatus;
import com.uniconnect.model.TimeSlot;
import com.uniconnect.model.User;
import com.uniconnect.repository.AppointmentRepository;
import com.uniconnect.repository.NotificationRepository;
import com.uniconnect.repository.TimeSlotRepository;
import com.uniconnect.repository.UserRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory repositories used by the console demo. They implement the same interfaces as the JDBC classes,
 * so the real services run unchanged without a database.
 */
// OOP[SOLID]: LSP/DIP - any class implementing the repository interfaces can be plugged into the services
final class InMemoryStores {

    private InMemoryStores() {
    }

    /**
     * A generic map-backed repository. Subclasses add the entity specific queries.
     *
     * @param <T> the entity type
     */
    // OOP[Generics]: generic base class with a bounded type parameter T extends Identifiable
    // OOP[Abstraction]: abstract class that implements the shared part of Repository<T> and leaves the setter of the id abstract
    abstract static class MapRepository<T extends Identifiable> implements Repository<T> {
        protected final Map<Long, T> rows = new LinkedHashMap<>();
        private final AtomicLong nextId = new AtomicLong(1);

        protected abstract void assignId(T entity, long id);

        @Override
        public synchronized T save(T entity) {
            if (entity.getId() == 0L) {
                assignId(entity, nextId.getAndIncrement());
            }
            rows.put(entity.getId(), entity);
            return entity;
        }

        @Override
        public synchronized Optional<T> findById(long id) {
            return Optional.ofNullable(rows.get(id));
        }

        @Override
        public synchronized List<T> findAll() {
            return new ArrayList<>(rows.values());
        }

        @Override
        public synchronized boolean deleteById(long id) {
            return rows.remove(id) != null;
        }
    }

    /** In-memory users. */
    static final class Users extends MapRepository<User> implements UserRepository {
        @Override
        protected void assignId(User entity, long id) {
            entity.setId(id);
        }

        @Override
        public synchronized Optional<User> findByEmail(String email) {
            return rows.values().stream().filter(u -> u.getEmail().equalsIgnoreCase(email)).findFirst();
        }

        @Override
        public synchronized List<User> findByRole(Role role) {
            return rows.values().stream().filter(u -> u.getRole() == role).toList();
        }

        @Override
        public synchronized long countByRole(Role role) {
            return findByRole(role).size();
        }
    }

    /** In-memory slots. */
    static final class Slots extends MapRepository<TimeSlot> implements TimeSlotRepository {
        @Override
        protected void assignId(TimeSlot entity, long id) {
            entity.setId(id);
        }

        @Override
        public synchronized List<TimeSlot> findByTeacherBetween(long teacherId, LocalDate from, LocalDate to) {
            return rows.values().stream().filter(s -> s.getTeacherId() == teacherId)
                    .filter(s -> !s.getDate().isBefore(from) && !s.getDate().isAfter(to)).sorted().toList();
        }

        @Override
        public synchronized List<TimeSlot> findByTeacher(long teacherId) {
            return rows.values().stream().filter(s -> s.getTeacherId() == teacherId).sorted().toList();
        }

        @Override
        public synchronized void updateStatus(long slotId, SlotStatus status) {
            rows.get(slotId).setStatus(status);
        }

        @Override
        public synchronized long countAvailableFrom(long teacherId, LocalDate from) {
            return rows.values().stream().filter(s -> s.getTeacherId() == teacherId)
                    .filter(s -> s.getStatus() == SlotStatus.AVAILABLE && !s.getDate().isBefore(from)).count();
        }
    }

    /** In-memory appointments. One active appointment per slot is enforced like the database index does. */
    static final class Appointments extends MapRepository<Appointment> implements AppointmentRepository {
        @Override
        protected void assignId(Appointment entity, long id) {
            entity.setId(id);
        }

        @Override
        public synchronized Appointment insertBooking(Appointment appointment) throws SlotAlreadyBookedException {
            if (slotHasActiveAppointment(appointment.getSlot().getId())) {
                throw new SlotAlreadyBookedException(appointment.getSlot().getId());
            }
            return save(appointment);
        }

        @Override
        public synchronized void updateBooking(Appointment appointment) {
            rows.put(appointment.getId(), appointment);
        }

        @Override
        public synchronized List<Appointment> findByStudent(long studentId) {
            return rows.values().stream().filter(a -> a.getStudent().getId() == studentId).toList();
        }

        @Override
        public synchronized List<Appointment> findByTeacher(long teacherId) {
            return rows.values().stream().filter(a -> a.getTeacher().getId() == teacherId).toList();
        }

        @Override
        public synchronized long countActiveForStudentOn(long studentId, LocalDate date) {
            return rows.values().stream().filter(a -> a.getStudent().getId() == studentId)
                    .filter(a -> a.getSlot().getDate().equals(date)).filter(a -> a.getStatus().isActive()).count();
        }

        @Override
        public synchronized boolean slotHasActiveAppointment(long slotId) {
            return rows.values().stream().filter(a -> a.getSlot().getId() == slotId)
                    .anyMatch(a -> a.getStatus() == AppointmentStatus.PENDING
                            || a.getStatus() == AppointmentStatus.APPROVED
                            || a.getStatus() == AppointmentStatus.RESCHEDULE_PROPOSED);
        }

        @Override
        public synchronized boolean slotHasApprovedAppointment(long slotId) {
            return rows.values().stream().filter(a -> a.getSlot().getId() == slotId)
                    .anyMatch(a -> a.getStatus() == AppointmentStatus.APPROVED);
        }

        @Override
        public synchronized List<Appointment> findApprovedEndedBefore(LocalDateTime now) {
            return rows.values().stream().filter(a -> a.getStatus() == AppointmentStatus.APPROVED)
                    .filter(a -> a.getSlot().getDate().atTime(a.getSlot().getEnd()).compareTo(now) <= 0).toList();
        }

        @Override
        public synchronized Map<AppointmentStatus, Long> countByStatus() {
            Map<AppointmentStatus, Long> result = new EnumMap<>(AppointmentStatus.class);
            for (AppointmentStatus status : AppointmentStatus.values()) {
                result.put(status, rows.values().stream().filter(a -> a.getStatus() == status).count());
            }
            return result;
        }
    }

    /** In-memory notifications. */
    static final class Notifications extends MapRepository<Notification> implements NotificationRepository {
        @Override
        protected void assignId(Notification entity, long id) {
            entity.setId(id);
        }

        @Override
        public synchronized List<Notification> findByRecipient(long recipientId) {
            return rows.values().stream().filter(n -> n.getRecipientId() == recipientId).toList();
        }

        @Override
        public synchronized long countUnread(long recipientId) {
            return findByRecipient(recipientId).stream().filter(n -> !n.isRead()).count();
        }

        @Override
        public synchronized boolean markRead(long notificationId, long recipientId) {
            Notification notification = rows.get(notificationId);
            if (notification == null || notification.getRecipientId() != recipientId) {
                return false;
            }
            notification.markRead();
            return true;
        }

        @Override
        public synchronized void markAllRead(long recipientId) {
            findByRecipient(recipientId).forEach(Notification::markRead);
        }
    }

    /**
     * A transaction runner that simply runs the work (memory has nothing to roll back).
     *
     * @return the runner
     */
    static TransactionRunner directRunner() {
        // OOP[Nested Classes]: anonymous class implementing the TransactionRunner interface
        return new TransactionRunner() {
            @Override
            public <T, E extends Exception> T inTransaction(TransactionWork<T, E> work) throws E {
                return work.run();
            }
        };
    }
}
