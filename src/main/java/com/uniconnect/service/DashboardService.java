package com.uniconnect.service;

import com.uniconnect.model.Appointment;
import com.uniconnect.model.AppointmentStatus;
import com.uniconnect.model.User;
import com.uniconnect.repository.NotificationRepository;
import com.uniconnect.repository.TimeSlotRepository;
import com.uniconnect.util.DateTimeUtil;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Builds the short summary text and the counters shown at the top of each role's dashboard.
 */
public class DashboardService {
    private final AppointmentService appointmentService;
    private final AnnouncementService announcementService;
    private final MessageService messageService;
    private final NotificationRepository notifications;
    private final TimeSlotRepository slots;
    private final AdminOverviewService overviewService;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param appointmentService  source of appointment counts
     * @param announcementService source of unread announcement counts
     * @param messageService      source of unread inquiry counts
     * @param notifications       notification storage
     * @param slots               slot storage
     * @param overviewService     source of administrator totals
     * @param clock               the time source
     */
    public DashboardService(AppointmentService appointmentService, AnnouncementService announcementService,
                            MessageService messageService, NotificationRepository notifications,
                            TimeSlotRepository slots, AdminOverviewService overviewService, Clock clock) {
        this.appointmentService = appointmentService;
        this.announcementService = announcementService;
        this.messageService = messageService;
        this.notifications = notifications;
        this.slots = slots;
        this.overviewService = overviewService;
        this.clock = clock;
    }

    /**
     * The dashboard of one user.
     *
     * @param summary   text produced by {@code User.getDashboardSummary()}
     * @param roleLabel the readable role name
     * @param stats     named counters in a stable order
     */
    public record Dashboard(String summary, String roleLabel, Map<String, Long> stats) {
    }

    /**
     * Builds the dashboard for a user.
     *
     * @param actor the signed-in user
     * @return summary, role label and counters
     */
    public Dashboard forUser(User actor) {
        // OOP[Runtime Polymorphism]: the User reference calls the subclass version of getDashboardSummary()
        String summary = actor.getDashboardSummary();
        // OOP[Collections]: TreeMap keeps the counters sorted by name
        Map<String, Long> stats = new TreeMap<>();
        switch (actor.getRole()) {
            case STUDENT -> fillStudent(actor, stats);
            case TEACHER -> fillTeacher(actor, stats);
            case ADMIN -> fillAdmin(stats);
        }
        return new Dashboard(summary, actor.getRoleLabel(), stats);
    }

    private void fillStudent(User actor, Map<String, Long> stats) {
        List<Appointment> mine = appointmentService.listFor(actor, null);
        stats.put("pending", countStatus(mine, AppointmentStatus.PENDING));
        stats.put("approved", countStatus(mine, AppointmentStatus.APPROVED));
        stats.put("unreadNotifications", notifications.countUnread(actor.getId()));
        stats.put("unreadAnnouncements", announcementService.unreadCount(actor));
    }

    private void fillTeacher(User actor, Map<String, Long> stats) {
        List<Appointment> mine = appointmentService.listFor(actor, null);
        stats.put("pendingRequests", countStatus(mine, AppointmentStatus.PENDING));
        stats.put("approvedUpcoming", countStatus(mine, AppointmentStatus.APPROVED));
        stats.put("openSlots", slots.countAvailableFrom(actor.getId(), DateTimeUtil.today(clock)));
        stats.put("unreadMessages", messageService.unreadCount(actor));
    }

    private void fillAdmin(Map<String, Long> stats) {
        AdminOverviewService.Overview overview = overviewService.overview();
        stats.put("users", overview.totalUsers());
        stats.put("appointments", overview.appointmentsByStatus().values().stream().mapToLong(Long::longValue).sum());
        stats.put("announcements", overview.announcements());
        stats.put("departments", overview.departments());
    }

    private static long countStatus(List<Appointment> appointments, AppointmentStatus status) {
        return appointments.stream().filter(a -> a.getStatus() == status).count();
    }
}
