package com.uniconnect.service;

import com.uniconnect.repository.AnnouncementRepository;
import com.uniconnect.repository.AppointmentRepository;
import com.uniconnect.repository.Database;
import com.uniconnect.repository.DepartmentRepository;
import com.uniconnect.repository.JdbcAnnouncementRepository;
import com.uniconnect.repository.JdbcAppointmentRepository;
import com.uniconnect.repository.JdbcDepartmentRepository;
import com.uniconnect.repository.JdbcMessageRepository;
import com.uniconnect.repository.JdbcNotificationRepository;
import com.uniconnect.repository.JdbcScheduleRepository;
import com.uniconnect.repository.JdbcTimeSlotRepository;
import com.uniconnect.repository.JdbcUserRepository;
import com.uniconnect.repository.MessageRepository;
import com.uniconnect.repository.NotificationRepository;
import com.uniconnect.repository.ScheduleRepository;
import com.uniconnect.repository.TimeSlotRepository;
import com.uniconnect.repository.UserRepository;
import com.uniconnect.util.LoginRateLimiter;

/**
 * Wires the whole application together: database, repositories, services and the observers.
 * This is the only place that knows which concrete classes are used.
 */
// OOP[SOLID]: OCP/DIP - swapping a repository implementation means changing only this wiring class
public class AppContext implements AutoCloseable {
    private final AppConfig config;
    private final AuthService authService;
    private final UserService userService;
    private final DirectoryService directoryService;
    private final ScheduleService scheduleService;
    private final AppointmentService appointmentService;
    private final NotificationService notificationService;
    private final AnnouncementService announcementService;
    private final MessageService messageService;
    private final DashboardService dashboardService;
    private final AdminOverviewService overviewService;
    private final AppointmentCompletionTask completionTask;

    /**
     * Builds everything, creates the schema and seeds demo data when the database is empty.
     *
     * @param config the settings
     */
    public AppContext(AppConfig config) {
        this.config = config;
        Database database = new Database(config.dbPath());
        // OOP[Runtime Polymorphism]: variables use the interface types; the Jdbc objects are chosen only here and the services call their overridden methods
        UserRepository users = new JdbcUserRepository(database);
        DepartmentRepository departments = new JdbcDepartmentRepository(database);
        TimeSlotRepository slots = new JdbcTimeSlotRepository(database);
        ScheduleRepository schedules = new JdbcScheduleRepository(database);
        AppointmentRepository appointments = new JdbcAppointmentRepository(database, users, slots);
        MessageRepository messages = new JdbcMessageRepository(database);
        AnnouncementRepository announcements = new JdbcAnnouncementRepository(database);
        NotificationRepository notifications = new JdbcNotificationRepository(database);

        // OOP[Design Patterns]: Singleton pattern - one shared session store for the whole server
        SessionManager sessions = SessionManager.getInstance();
        AppointmentEventPublisher publisher = new AppointmentEventPublisher();
        this.notificationService = new NotificationService(notifications, config.clock());
        this.overviewService = new AdminOverviewService(users, appointments, announcements, departments);
        publisher.subscribe(notificationService);
        publisher.subscribe(overviewService);

        this.authService = new AuthService(users, departments, sessions, new LoginRateLimiter());
        this.userService = new UserService(users, departments);
        this.directoryService = new DirectoryService(users, departments, slots, schedules, config.clock());
        this.scheduleService = new ScheduleService(slots, schedules, appointments, config.clock());
        this.appointmentService = new AppointmentService(appointments, slots, users, database, publisher,
                config.clock());
        this.announcementService = new AnnouncementService(announcements, users, departments, notificationService,
                config.clock());
        this.messageService = new MessageService(messages, users, config.clock());
        this.dashboardService = new DashboardService(appointmentService, announcementService, messageService,
                notifications, slots, overviewService, config.clock());
        this.completionTask = new AppointmentCompletionTask(appointmentService);

        if (database.isEmpty()) {
            new DemoDataSeeder(users, departments, slots, schedules, appointmentService, announcementService,
                    messageService, config.clock()).seed();
        }
    }

    /** Starts the background job that completes past appointments. */
    public void startBackgroundJobs() {
        completionTask.start();
    }

    @Override
    public void close() {
        completionTask.stop();
    }

    /** @return the start-up settings */
    public AppConfig getConfig() {
        return config;
    }

    /** @return the login and session service */
    public AuthService auth() {
        return authService;
    }

    /** @return the user administration service */
    public UserService users() {
        return userService;
    }

    /** @return the faculty directory service */
    public DirectoryService directory() {
        return directoryService;
    }

    /** @return the slot and timetable service */
    public ScheduleService schedule() {
        return scheduleService;
    }

    /** @return the appointment service */
    public AppointmentService appointments() {
        return appointmentService;
    }

    /** @return the notification service */
    public NotificationService notifications() {
        return notificationService;
    }

    /** @return the announcement service */
    public AnnouncementService announcements() {
        return announcementService;
    }

    /** @return the inquiry service */
    public MessageService messages() {
        return messageService;
    }

    /** @return the dashboard service */
    public DashboardService dashboard() {
        return dashboardService;
    }

    /** @return the administrator overview service */
    public AdminOverviewService overview() {
        return overviewService;
    }
}
