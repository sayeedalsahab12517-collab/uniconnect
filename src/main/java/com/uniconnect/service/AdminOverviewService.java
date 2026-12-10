package com.uniconnect.service;

import com.uniconnect.interfaces.AppointmentListener;
import com.uniconnect.model.Appointment;
import com.uniconnect.model.AppointmentEvent;
import com.uniconnect.model.AppointmentStatus;
import com.uniconnect.model.Role;
import com.uniconnect.repository.AnnouncementRepository;
import com.uniconnect.repository.AppointmentRepository;
import com.uniconnect.repository.DepartmentRepository;
import com.uniconnect.repository.UserRepository;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Totals and recent activity for the administrator. It also listens to appointment events (Observer pattern)
 * to keep a short list of the latest activity.
 */
public class AdminOverviewService implements AppointmentListener {
    private static final int RECENT_LIMIT = 15;

    private final UserRepository users;
    private final AppointmentRepository appointments;
    private final AnnouncementRepository announcements;
    private final DepartmentRepository departments;
    // OOP[Collections]: a Deque used as a bounded "latest first" list
    private final Deque<ActivityEntry> recent = new ArrayDeque<>();

    /**
     * Creates the service and fills the activity list from the latest stored appointments.
     *
     * @param users         user storage
     * @param appointments  appointment storage
     * @param announcements announcement storage
     * @param departments   department storage
     */
    public AdminOverviewService(UserRepository users, AppointmentRepository appointments,
                                AnnouncementRepository announcements, DepartmentRepository departments) {
        this.users = users;
        this.appointments = appointments;
        this.announcements = announcements;
        this.departments = departments;
        loadRecentFromStorage();
    }

    /**
     * One line of the activity feed.
     *
     * @param when when it happened
     * @param text what happened
     */
    // OOP[Nested Classes]: static nested record used as a small value object
    public record ActivityEntry(LocalDateTime when, String text) {
    }

    /**
     * The numbers shown on the administrator dashboard.
     *
     * @param totalUsers         all users
     * @param students           number of students
     * @param teachers           number of teachers
     * @param admins             number of administrators
     * @param appointmentsByStatus appointments per status
     * @param announcements      number of announcements
     * @param departments        number of departments
     * @param recentActivity     latest activity, newest first
     */
    public record Overview(long totalUsers, long students, long teachers, long admins,
                           Map<AppointmentStatus, Long> appointmentsByStatus, long announcements, long departments,
                           List<ActivityEntry> recentActivity) {
    }

    /**
     * Collects the overview numbers.
     *
     * @return the overview
     */
    public Overview overview() {
        long students = users.countByRole(Role.STUDENT);
        long teachers = users.countByRole(Role.TEACHER);
        long admins = users.countByRole(Role.ADMIN);
        // OOP[Collections]: TreeMap sorts the statuses by their enum order
        Map<AppointmentStatus, Long> byStatus = new TreeMap<>(appointments.countByStatus());
        List<ActivityEntry> activity;
        synchronized (recent) {
            // OOP[Collections]: explicit Iterator walks the deque and copies it
            activity = new ArrayList<>();
            java.util.Iterator<ActivityEntry> iterator = recent.iterator();
            while (iterator.hasNext()) {
                activity.add(iterator.next());
            }
        }
        return new Overview(students + teachers + admins, students, teachers, admins, byStatus,
                announcements.count(), departments.count(), activity);
    }

    @Override
    public void onAppointmentEvent(AppointmentEvent event) {
        String text = "Appointment #" + event.getSnapshot().getAppointmentId() + " ("
                + event.getSnapshot().getStudentName() + " with " + event.getSnapshot().getTeacherName() + "): "
                + event.getType().name().toLowerCase().replace('_', ' ');
        record(new ActivityEntry(event.getOccurredAt(), text));
    }

    private void record(ActivityEntry entry) {
        synchronized (recent) {
            recent.addFirst(entry);
            while (recent.size() > RECENT_LIMIT) {
                recent.removeLast();
            }
        }
    }

    private void loadRecentFromStorage() {
        List<Appointment> latest = new ArrayList<>(appointments.findAll());
        latest.sort(Comparator.comparing(Appointment::getUpdatedAt));
        int from = Math.max(0, latest.size() - RECENT_LIMIT);
        for (Appointment appointment : latest.subList(from, latest.size())) {
            record(new ActivityEntry(appointment.getUpdatedAt(), "Appointment #" + appointment.getId() + " ("
                    + appointment.getStudent().getName() + " with " + appointment.getTeacher().getName() + "): "
                    + appointment.getStatus().getLabel().toLowerCase()));
        }
    }
}
