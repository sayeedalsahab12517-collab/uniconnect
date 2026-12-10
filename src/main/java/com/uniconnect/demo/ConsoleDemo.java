package com.uniconnect.demo;

import com.uniconnect.exception.IllegalStatusTransitionException;
import com.uniconnect.exception.SlotAlreadyBookedException;
import com.uniconnect.exception.UnauthorizedActionException;
import com.uniconnect.exception.ValidationException;
import com.uniconnect.interfaces.Notifiable;
import com.uniconnect.interfaces.Repository;
import com.uniconnect.model.Admin;
import com.uniconnect.model.Appointment;
import com.uniconnect.model.AppointmentSnapshot;
import com.uniconnect.model.AppointmentStatus;
import com.uniconnect.model.Audience;
import com.uniconnect.model.Course;
import com.uniconnect.model.Department;
import com.uniconnect.model.HeadOfDepartment;
import com.uniconnect.model.Message;
import com.uniconnect.model.MessageThread;
import com.uniconnect.model.Notification;
import com.uniconnect.model.Result;
import com.uniconnect.model.Role;
import com.uniconnect.model.Schedule;
import com.uniconnect.model.Student;
import com.uniconnect.model.Teacher;
import com.uniconnect.model.TimeRange;
import com.uniconnect.model.TimeSlot;
import com.uniconnect.model.User;
import com.uniconnect.service.AppointmentEventPublisher;
import com.uniconnect.service.AppointmentService;
import com.uniconnect.service.NotificationFactory;
import com.uniconnect.service.NotificationService;
import com.uniconnect.service.SessionManager;
import com.uniconnect.service.TeacherSearchStrategies;
import com.uniconnect.service.UserFactory;
import com.uniconnect.util.Constants;
import com.uniconnect.util.IdGenerator;
import com.uniconnect.util.PasswordHasher;
import com.uniconnect.util.Validator;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * A walkthrough of all 30 object-oriented concepts of the project, printed to the terminal.
 * It needs no database and no web server: it uses in-memory repositories behind the same interfaces and the
 * real service classes. Start it with {@code java -jar uniconnect.jar --demo}.
 */
public final class ConsoleDemo {
    private static final String PASSWORD = "Demo@1234";
    private static final Clock NOW = Clock.fixed(Instant.parse("2026-12-07T04:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TOMORROW = LocalDate.of(2026, 12, 8);

    private final InMemoryStores.Users users = new InMemoryStores.Users();
    private final InMemoryStores.Slots slots = new InMemoryStores.Slots();
    private final InMemoryStores.Appointments appointments = new InMemoryStores.Appointments();
    private final InMemoryStores.Notifications notifications = new InMemoryStores.Notifications();
    private final AppointmentEventPublisher publisher = new AppointmentEventPublisher();
    private final NotificationService notificationService = new NotificationService(notifications, NOW);
    private final AppointmentService service = new AppointmentService(appointments, slots, users,
            InMemoryStores.directRunner(), publisher, NOW);

    private Teacher drAkter;
    private Teacher mrHasan;
    private Student ayesha;
    private Student tanvir;
    private Student mim;
    private Admin admin;
    private TimeSlot slotA;
    private TimeSlot slotB;
    private TimeSlot slotC;
    private TimeSlot slotD;
    private TimeSlot pastSlot;
    private Appointment firstAppointment;
    private int section;

    private ConsoleDemo() {
    }

    /**
     * Runs the whole demo. Any failed check throws an exception, so the caller can exit with an error code.
     */
    public static void run() {
        ConsoleDemo demo = new ConsoleDemo();
        try {
            demo.runAll();
        } catch (IOException | InterruptedException | ReflectiveOperationException e) {
            throw new IllegalStateException("The demo failed: " + e.getMessage(), e);
        }
    }

    private void runAll() throws IOException, InterruptedException, ReflectiveOperationException {
        banner("UniConnect - console walkthrough of the 30 OOP concepts (no server, no database)");
        setUp();
        classesAndObjects();
        encapsulation();
        inheritance();
        overriding();
        overloading();
        runtimePolymorphism();
        abstraction();
        interfaces();
        constructors();
        thisAndSuper();
        staticMembers();
        finalKeyword();
        accessModifiers();
        exceptionHandling();
        packagesAndImports();
        collections();
        generics();
        enums();
        composition();
        nestedClasses();
        lambdasAndStreams();
        comparableAndComparator();
        equalsHashCodeToString();
        instanceofAndCasting();
        designPatterns();
        solid();
        cloningAndSnapshot();
        varargsAndSwitch();
        multithreading();
        fileIo();
        banner("DONE - all " + section + " concepts demonstrated, every check passed");
    }

    private void setUp() {
        drAkter = (Teacher) users.save(UserFactory.create(Role.TEACHER, "Dr. Nasrin Akter", "nasrin@uniconnect.edu",
                PASSWORD, Map.of("employeeId", "EMP-1", "designation", "Professor", "department", "CSE",
                        "office", "Room 405", "headOfDepartment", "true")));
        mrHasan = (Teacher) users.save(UserFactory.create(Role.TEACHER, "Mr. Rafiq Hasan", "rafiq@uniconnect.edu",
                PASSWORD, Map.of("employeeId", "EMP-2", "designation", "Lecturer", "department", "EEE")));
        ayesha = (Student) users.save(UserFactory.create(Role.STUDENT, "Ayesha Rahman", "ayesha@uniconnect.edu",
                PASSWORD, Map.of("studentId", "252-15-101", "department", "CSE", "semester", "3")));
        tanvir = (Student) users.save(UserFactory.create(Role.STUDENT, "Tanvir Ahmed", "tanvir@uniconnect.edu",
                PASSWORD, Map.of("studentId", "252-15-102", "department", "CSE", "semester", "5")));
        mim = (Student) users.save(UserFactory.create(Role.STUDENT, "Mim Chowdhury", "mim@uniconnect.edu",
                PASSWORD, Map.of("studentId", "252-15-103", "department", "EEE", "semester", "2")));
        admin = (Admin) users.save(UserFactory.create(Role.ADMIN, "University Administrator",
                "admin@uniconnect.edu", PASSWORD, Map.of()));
        slotA = slots.save(new TimeSlot(0L, drAkter.getId(), TOMORROW, LocalTime.of(10, 0), LocalTime.of(10, 30)));
        slotB = slots.save(new TimeSlot(0L, drAkter.getId(), TOMORROW, LocalTime.of(10, 30), LocalTime.of(11, 0)));
        slotC = slots.save(new TimeSlot(0L, drAkter.getId(), TOMORROW, LocalTime.of(11, 0), LocalTime.of(11, 30)));
        slotD = slots.save(new TimeSlot(0L, drAkter.getId(), TOMORROW, LocalTime.of(11, 30), LocalTime.of(12, 0)));
        pastSlot = slots.save(new TimeSlot(0L, drAkter.getId(), LocalDate.of(2026, 12, 6), LocalTime.of(9, 0),
                LocalTime.of(9, 30)));
        publisher.subscribe(notificationService);
        say("Prepared 2 teachers, 3 students, 1 admin and 5 consultation slots. Today in the demo is 2026-12-07.");
    }

    // ---------------------------------------------------------------- 1 - 7

    private void classesAndObjects() {
        begin("Classes and objects");
        Student student = new Student(0L, "Demo Student", "demo@uniconnect.edu", PasswordHasher.hash(PASSWORD),
                "252-15-999", "CSE", 1);
        say("A class is a blueprint, an object is one real thing built from it: " + student);
        say("Another object of the same class: " + ayesha);
    }

    private void encapsulation() {
        begin("Encapsulation");
        say("Fields are private; the setter validates. Trying setName(\"\")...");
        try {
            ayesha.setName("");
            throw new IllegalStateException("An empty name must be rejected");
        } catch (ValidationException e) {
            say("Rejected by the setter: " + e.getMessage());
        }
        TimeRange range = new TimeRange(LocalTime.of(9, 0), LocalTime.of(10, 0));
        say("TimeRange is immutable (no setters): " + range + ", " + range.minutes() + " minutes");
    }

    private void inheritance() {
        begin("Inheritance");
        StringBuilder chain = new StringBuilder();
        for (Class<?> type = HeadOfDepartment.class; type != null; type = type.getSuperclass()) {
            chain.append(type.getSimpleName()).append(type == Object.class ? "" : " -> ");
        }
        say("Multilevel chain: " + chain);
        say("Single inheritance: Student -> User, Admin -> User. Notification hierarchy: "
                + "AppointmentNotification, AnnouncementNotification, SystemNotification -> Notification");
    }

    private void overriding() {
        begin("Polymorphism-Overriding");
        List<User> people = List.of(ayesha, drAkter, admin);
        for (User person : people) {
            say(person.getRoleLabel() + ": " + person.getDashboardSummary());
        }
        Notification system = NotificationFactory.system(ayesha.getId(), "Welcome", "Your account is ready", NOW.instant()
                .atZone(NOW.getZone()).toLocalDateTime());
        say("Notification.render() is overridden too: " + system.render());
    }

    private void overloading() {
        begin("Polymorphism-Overloading");
        drAkter.addScheduleEntry(new Schedule(1L, drAkter.getId(), DayOfWeek.MONDAY, LocalTime.of(9, 0),
                LocalTime.of(17, 0), "CSE201", "B-302"));
        TeacherSearchStrategies search = new TeacherSearchStrategies(List.of(drAkter, mrHasan));
        say("searchTeachers(String)                  -> " + names(search.searchTeachers("akter")));
        say("searchTeachers(String, String)          -> " + names(search.searchTeachers("", "EEE")));
        say("searchTeachers(String, String, Day)     -> " + names(search.searchTeachers("", "CSE", DayOfWeek.TUESDAY)));
    }

    private void runtimePolymorphism() {
        begin("Runtime Polymorphism");
        List<User> people = new ArrayList<>(List.of(ayesha, drAkter, admin, new HeadOfDepartment(drAkter)));
        for (User person : people) {
            say("User reference holding a " + person.getClass().getSimpleName() + " -> " + person.getRoleLabel());
        }
        try {
            service.book(ayesha, slotA.getId(), "Runtime polymorphism demo");
        } catch (SlotAlreadyBookedException e) {
            throw new IllegalStateException(e);
        }
        List<Notification> inbox = notificationService.list(drAkter);
        for (Notification notification : inbox) {
            say("Notification reference holding a " + notification.getClass().getSimpleName() + " -> "
                    + notification.render());
        }
        check(!inbox.isEmpty(), "booking must notify the teacher");
        firstAppointment = appointments.findAll().get(0);
    }

    private void abstraction() {
        begin("Abstraction");
        say("User is abstract: " + Modifier.isAbstract(User.class.getModifiers())
                + ". Abstract methods: getDashboardSummary(), getRoleLabel(). Concrete shared method: matchesPassword().");
        say("matchesPassword(\"Demo@1234\") on a Student: " + ayesha.matchesPassword(PASSWORD));
    }

    // ---------------------------------------------------------------- 8 - 13

    private void interfaces() {
        begin("Interfaces");
        say("TimeSlot implements Identifiable, Bookable and Comparable<TimeSlot> (one class, several interfaces).");
        say("Default method Bookable.bookingState(): " + slotD.bookingState());
        say("Static interface method Notifiable.formatLine(): " + Notifiable.formatLine("Demo", "Title", "Body"));
        Map<Long, User> byId = Repository.indexById(users.findAll());
        say("Static method Repository.indexById() built a map with " + byId.size() + " users.");
    }

    private void constructors() {
        begin("Constructors");
        Department empty = new Department();
        Department full = new Department("CSE", "Computer Science & Engineering");
        Teacher copy = new Teacher(drAkter);
        Teacher chained = new Teacher(0L, "Chained Teacher", "chained@uniconnect.edu", "hash", "EMP-9", "Lecturer", "CSE");
        say("Default: " + empty + " | Parameterized: " + full);
        say("Copy constructor: " + copy.getName() + " (same data, new object: " + (copy != drAkter) + ")");
        say("Chaining: the 7-argument Teacher constructor calls this(...) which calls super(...): " + chained.getName());
    }

    private void thisAndSuper() {
        begin("this and super");
        HeadOfDepartment head = new HeadOfDepartment(drAkter);
        say("HeadOfDepartment calls super(...) to reuse Teacher/User setup; setters use this.field = value.");
        say("Teacher summary: " + drAkter.getDashboardSummary());
        say("Head summary (overrides and extends the teacher's): " + head.getDashboardSummary());
    }

    private void staticMembers() {
        begin("Static Members");
        say("Static counter IdGenerator.nextId(): " + IdGenerator.nextId() + ", then " + IdGenerator.nextId());
        say("Static method IdGenerator.nextCode(\"STU\"): " + IdGenerator.nextCode("STU"));
        say("Static constant Constants.MAX_ACTIVE_APPOINTMENTS_PER_DAY = " + Constants.MAX_ACTIVE_APPOINTMENTS_PER_DAY);
    }

    private void finalKeyword() throws ReflectiveOperationException {
        begin("Final Keyword");
        final int limit = Constants.MAX_ACTIVE_APPOINTMENTS_PER_DAY;
        say("final variable: limit = " + limit);
        say("final method User.setName: " + Modifier.isFinal(User.class.getMethod("setName", String.class).getModifiers()));
        say("final classes: TimeRange=" + Modifier.isFinal(TimeRange.class.getModifiers())
                + ", Constants=" + Modifier.isFinal(Constants.class.getModifiers()));
    }

    private void accessModifiers() throws ReflectiveOperationException {
        begin("Access Modifiers");
        say("private   : Teacher.designation -> "
                + Modifier.toString(Teacher.class.getDeclaredField("designation").getModifiers()));
        say("protected : User constructor -> "
                + Modifier.toString(User.class.getDeclaredConstructor(long.class, String.class, String.class,
                        String.class, Role.class).getModifiers()));
        say("package   : Appointment.touch -> '"
                + Modifier.toString(Appointment.class.getDeclaredMethod("touch", java.time.LocalDateTime.class)
                        .getModifiers()) + "' (empty means package-private)");
        say("public    : User.getName -> " + Modifier.toString(User.class.getMethod("getName").getModifiers()));
    }

    // ---------------------------------------------------------------- 14 - 19

    private void exceptionHandling() throws IOException {
        begin("Exception Handling");
        try {
            service.book(tanvir, slotA.getId(), "Same slot");
            throw new IllegalStateException("Double booking must fail");
        } catch (SlotAlreadyBookedException e) {
            say("Checked SlotAlreadyBookedException (rule 1, double booking): slot " + e.getSlotId());
        }
        expectValidation(() -> service.book(tanvir, pastSlot.getId(), "Too late"), "rule 2, booking in the past");
        try {
            service.approve(mrHasan, firstAppointment.getId());
            throw new IllegalStateException("Only the owning teacher may decide");
        } catch (UnauthorizedActionException | SlotAlreadyBookedException e) {
            say("Multi-catch of two unrelated types (rule 4): " + e.getClass().getSimpleName() + " - " + e.getMessage());
        }
        try {
            service.reject(drAkter, firstAppointment.getId(), "Please come next week");
            service.approve(drAkter, firstAppointment.getId());
            throw new IllegalStateException("REJECTED -> APPROVED must fail");
        } catch (IllegalStatusTransitionException e) {
            say("Unchecked IllegalStatusTransitionException (rule 6): " + e.getMessage());
        } catch (SlotAlreadyBookedException e) {
            throw new IllegalStateException(e);
        } finally {
            say("finally block always runs (cleanup or logging goes here).");
        }
        try (BufferedReader reader = new BufferedReader(new StringReader("first line\nsecond line"))) {
            say("try-with-resources closes the reader automatically; first line: " + reader.readLine());
        }
        bookDailyLimitDemo();
    }

    private void bookDailyLimitDemo() {
        try {
            service.book(tanvir, slotA.getId(), "Again after the rejection");
            service.book(tanvir, slotB.getId(), "Second");
            service.book(tanvir, slotC.getId(), "Third");
        } catch (SlotAlreadyBookedException e) {
            throw new IllegalStateException(e);
        }
        expectValidation(() -> service.book(tanvir, slotD.getId(), "Fourth"), "rule 3, daily limit of "
                + Constants.MAX_ACTIVE_APPOINTMENTS_PER_DAY);
    }

    private void packagesAndImports() {
        begin("Packages and Imports");
        say("model     : " + User.class.getPackageName());
        say("service   : " + AppointmentService.class.getPackageName());
        say("util      : " + Validator.class.getPackageName());
        say("demo      : " + ConsoleDemo.class.getPackageName() + " (this class imports from all of the above)");
    }

    private void collections() {
        begin("Collections");
        List<String> list = new ArrayList<>();
        Map<Long, String> map = new HashMap<>();
        Set<String> set = new HashSet<>();
        Deque<String> queue = new LinkedList<>();
        Map<String, Long> sorted = new TreeMap<>();
        for (User user : users.findAll()) {
            list.add(user.getName());
            map.put(user.getId(), user.getEmail());
            set.add(user.getRole().getLabel());
            queue.addLast(user.getName());
            sorted.put(user.getName(), user.getId());
        }
        say("ArrayList keeps order: " + list.size() + " names | HashMap id -> email: " + map.size()
                + " entries | HashSet removes duplicates: " + set);
        say("LinkedList used as a queue, first out: " + queue.pollFirst());
        say("TreeMap sorts by key: " + sorted.keySet());
        Iterator<String> iterator = list.iterator();
        while (iterator.hasNext()) {
            if (iterator.next().startsWith("Mr.")) {
                iterator.remove();
            }
        }
        say("Iterator.remove() dropped the names starting with Mr.: " + list.size() + " left");
    }

    private void generics() {
        begin("Generics");
        Result<String> good = Result.ok("saved");
        Result<String> bad = Result.fail("name is required");
        say("Result<String> ok: " + good.map(String::toUpperCase) + " | fail: " + bad);
        say("InMemoryStores.MapRepository<T extends Identifiable> is one generic class reused for users, slots, "
                + "appointments and notifications: " + users.count() + ", " + slots.count() + ", "
                + appointments.count() + ", " + notifications.count() + " rows.");
    }

    private void enums() {
        begin("Enums");
        say("AppointmentStatus.PENDING label=" + AppointmentStatus.PENDING.getLabel() + ", next="
                + AppointmentStatus.PENDING.allowedNext());
        say("REJECTED can go to APPROVED? " + AppointmentStatus.REJECTED.canTransitionTo(AppointmentStatus.APPROVED)
                + " | isFinal: " + AppointmentStatus.REJECTED.isFinal());
        say("Role.fromString(\"teacher\") = " + Role.fromString("teacher") + " | Audience.STUDENTS applies to a student: "
                + Audience.STUDENTS.appliesTo(Role.STUDENT, null));
    }

    private void composition() {
        begin("Composition and Aggregation");
        Department cse = new Department("CSE", "Computer Science & Engineering");
        cse.addCourses(new Course(1L, "CSE201", "Object-Oriented Programming", 3),
                new Course(2L, "CSE301", "Database Systems", 3));
        cse.addTeacher(drAkter);
        drAkter.addSlot(slotA);
        say("Composition: Teacher owns its slots -> " + drAkter.getSlots().size() + " slot(s), "
                + drAkter.getSchedule().size() + " class entry.");
        say("Aggregation: Department references teachers that exist on their own -> " + cse.directoryLines());
    }

    // ---------------------------------------------------------------- 20 - 24

    private void nestedClasses() {
        begin("Nested Classes");
        MessageThread thread = new MessageThread(1L, ayesha.getId(), drAkter.getId(), "Lab report");
        thread.reply(ayesha.getId(), "Is the diagram required?", NOW.instant().atZone(NOW.getZone()).toLocalDateTime());
        thread.reply(drAkter.getId(), "Yes, please include it.", NOW.instant().atZone(NOW.getZone()).toLocalDateTime());
        StringBuilder order = new StringBuilder();
        for (Message message : thread) {
            order.append(message.getBody()).append(" | ");
        }
        say("Inner class (MessageThread iterator) walks newest first: " + order);
        say("Static nested enum AppointmentEvent.Type: " + java.util.Arrays.toString(
                com.uniconnect.model.AppointmentEvent.Type.values()));
        Comparator<Teacher> byOffice = new Comparator<>() {
            @Override
            public int compare(Teacher first, Teacher second) {
                return first.getOffice().compareTo(second.getOffice());
            }
        };
        say("Anonymous class (a Comparator written inline): " + names(sortedCopy(List.of(drAkter, mrHasan), byOffice)));
    }

    private void lambdasAndStreams() {
        begin("Lambdas and Streams");
        Map<Role, Long> perRole = users.findAll().stream()
                .collect(Collectors.groupingBy(User::getRole, TreeMap::new, Collectors.counting()));
        say("Stream + groupingBy: users per role = " + perRole);
        String students = users.findByRole(Role.STUDENT).stream().map(User::getName).sorted()
                .collect(Collectors.joining(", "));
        say("filter/map/sorted/joining: " + students);
        java.util.function.Predicate<User> isTeacher = user -> user.getRole() == Role.TEACHER;
        say("Lambda stored in a Predicate (a functional interface): teachers = "
                + users.findAll().stream().filter(isTeacher).count());
    }

    private void comparableAndComparator() {
        begin("Comparable and Comparator");
        List<Teacher> teachers = new ArrayList<>(List.of(mrHasan, drAkter));
        teachers.sort(Teacher.BY_NAME);
        say("Comparator Teacher.BY_NAME: " + names(teachers));
        List<TimeSlot> slotList = new ArrayList<>(List.of(slotD, slotA, slotC));
        java.util.Collections.sort(slotList);
        say("Comparable (natural order of TimeSlot): " + slotList.stream().map(s -> s.getStart().toString()).toList());
        List<Appointment> list = new ArrayList<>(appointments.findAll());
        list.sort(Appointment.BY_SLOT_TIME);
        say("Appointments sorted by slot time: " + list.size() + " appointments");
    }

    private void equalsHashCodeToString() {
        begin("equals hashCode toString");
        Course first = new Course(1L, "CSE201", "Object-Oriented Programming", 3);
        Course second = new Course(1L, "CSE201", "Object-Oriented Programming", 3);
        Set<Course> set = new HashSet<>(List.of(first));
        say("Two equal Course objects: equals=" + first.equals(second) + ", same hashCode="
                + (first.hashCode() == second.hashCode()) + ", found in a HashSet=" + set.contains(second));
        say("toString(): " + first);
    }

    private void instanceofAndCasting() {
        begin("instanceof and Casting");
        for (User user : users.findAll()) {
            if (user instanceof HeadOfDepartment head) {
                say("Pattern matching: " + head.getName() + " is a head of department");
            } else if (user instanceof Teacher teacher) {
                say("Pattern matching: " + teacher.getName() + " teaches in " + teacher.getDepartmentCode());
            } else if (user instanceof Student student) {
                say("Pattern matching: " + student.getName() + " is in semester " + student.getSemester());
            }
        }
        User someone = ayesha;
        try {
            Teacher wrong = (Teacher) someone;
            throw new IllegalStateException("The cast must fail for " + wrong);
        } catch (ClassCastException e) {
            say("An explicit cast of a Student to Teacher fails safely with ClassCastException.");
        }
    }

    // ---------------------------------------------------------------- 25 - 30

    private void designPatterns() {
        begin("Design Patterns");
        say("Singleton : SessionManager.getInstance() == SessionManager.getInstance() -> "
                + (SessionManager.getInstance() == SessionManager.getInstance()));
        say("Factory   : UserFactory.create(Role.ADMIN, ...) returns " + admin.getClass().getSimpleName()
                + "; NotificationFactory builds the right Notification subclass.");
        say("Repository: services talk to the UserRepository interface, here backed by " + users.getClass().getSimpleName());
        say("Observer  : AppointmentEventPublisher has " + publisher.listenerCount()
                + " listener(s); every status change creates a notification.");
        say("Strategy  : search rule chosen at run time -> "
                + names(new TeacherSearchStrategies(List.of(drAkter, mrHasan)).search("rafiq")));
        com.uniconnect.interfaces.SearchStrategy<Teacher> cseAkter = TeacherSearchStrategies.byName("akter")
                .and(TeacherSearchStrategies.byDepartment("CSE"));
        say("Strategy combined with default method and(): matches Dr. Akter = " + cseAkter.matches(drAkter));
    }

    private void solid() {
        begin("SOLID");
        say("SRP: AppointmentService only knows booking rules; JdbcAppointmentRepository only knows SQL.");
        say("OCP: new notification kinds are added by a new Notification subclass; services stay unchanged.");
        say("DIP: this very demo runs the real AppointmentService on in-memory repositories, "
                + "because it depends on interfaces injected through the constructor.");
        check(service != null && appointments.count() > 0, "services must work on in-memory repositories");
    }

    private void cloningAndSnapshot() {
        begin("Cloning and Snapshot");
        TimeSlot original = slotD;
        TimeSlot copy = original.clone();
        copy.setStatus(com.uniconnect.model.SlotStatus.BLOCKED);
        say("clone(): changing the copy to " + copy.getStatus() + " leaves the original " + original.getStatus());
        AppointmentSnapshot snapshot = appointments.findAll().get(0).snapshot();
        say("Immutable AppointmentSnapshot taken: " + snapshot);
    }

    private void varargsAndSwitch() {
        begin("Varargs and Switch Expressions");
        Validator.requireAll("name", "Ayesha", "email", "ayesha@uniconnect.edu", "department", "CSE");
        say("Validator.requireAll(String...) accepted any number of name/value pairs.");
        for (Role role : Role.values()) {
            String home = switch (role) {
                case STUDENT -> "faculty directory";
                case TEACHER -> "request queue";
                case ADMIN -> "activity overview";
            };
            say("switch expression: " + role + " lands on the " + home);
        }
        int pending = appointments.findAll().size();
        say("Ternary: " + pending + (pending == 1 ? " appointment" : " appointments") + " stored");
    }

    private void multithreading() throws InterruptedException {
        begin("Multithreading");
        TimeSlot contested = slots.save(new TimeSlot(0L, drAkter.getId(), LocalDate.of(2026, 12, 9),
                LocalTime.of(10, 0), LocalTime.of(10, 30)));
        AtomicInteger winners = new AtomicInteger();
        AtomicInteger losers = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        List<Future<?>> jobs = new ArrayList<>();
        for (Student student : List.of(ayesha, mim)) {
            jobs.add(pool.submit(() -> {
                start.await();
                try {
                    service.book(student, contested.getId(), "Concurrent booking");
                    winners.incrementAndGet();
                } catch (SlotAlreadyBookedException e) {
                    losers.incrementAndGet();
                }
                return null;
            }));
        }
        start.countDown();
        for (Future<?> job : jobs) {
            try {
                job.get(10, TimeUnit.SECONDS);
            } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException e) {
                throw new IllegalStateException(e);
            }
        }
        pool.shutdown();
        say("Two threads booked the same slot at once under the ReentrantLock: winners=" + winners.get()
                + ", rejected=" + losers.get());
        check(winners.get() == 1 && losers.get() == 1, "exactly one thread may win the slot");
        completeWithScheduler();
    }

    private void completeWithScheduler() throws InterruptedException {
        try {
            Appointment approved = service.listFor(mim, null).stream().findFirst()
                    .orElse(service.listFor(ayesha, null).get(0));
            service.approve(drAkter, approved.getId());
        } catch (SlotAlreadyBookedException e) {
            throw new IllegalStateException(e);
        }
        Clock later = Clock.fixed(Instant.parse("2026-12-20T04:00:00Z"), ZoneOffset.UTC);
        AppointmentService laterService = new AppointmentService(appointments, slots, users,
                InMemoryStores.directRunner(), publisher, later);
        CountDownLatch done = new CountDownLatch(1);
        AtomicInteger completed = new AtomicInteger();
        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
        scheduler.schedule(() -> {
            completed.set(laterService.completePastAppointments());
            done.countDown();
        }, 50, TimeUnit.MILLISECONDS);
        check(done.await(10, TimeUnit.SECONDS), "the scheduled task must run");
        scheduler.shutdown();
        say("ScheduledExecutorService task marked " + completed.get() + " past approved appointment(s) COMPLETED.");
        check(completed.get() >= 1, "at least one approved appointment must be completed");
    }

    private void fileIo() throws IOException {
        begin("File IO");
        Path file = Files.createTempFile("uniconnect-history", ".csv");
        try {
            service.exportCsvToFile(ayesha, file);
            try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                String header = reader.readLine();
                long rows = reader.lines().count();
                say("CSV written with try-with-resources and read back. Header: " + header);
                say("Data rows in the file: " + rows);
                check(header != null && header.startsWith("id,student"), "the CSV must start with its header");
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }

    // ---------------------------------------------------------------- helpers

    // OOP[Nested Classes]: private nested functional interface for an action that may throw the checked exception
    @FunctionalInterface
    private interface BookingAttempt {
        void run() throws SlotAlreadyBookedException;
    }

    private void expectValidation(BookingAttempt bookingAttempt, String rule) {
        try {
            bookingAttempt.run();
            throw new IllegalStateException("Expected a ValidationException for " + rule);
        } catch (ValidationException e) {
            say("Unchecked ValidationException (" + rule + "): " + e.getMessage());
        } catch (SlotAlreadyBookedException e) {
            throw new IllegalStateException("The slot was reported as booked instead of failing the rule: " + rule, e);
        }
    }

    private static String names(List<Teacher> teachers) {
        return teachers.stream().map(User::getName).collect(Collectors.toList()).toString();
    }

    private static List<Teacher> sortedCopy(List<Teacher> teachers, Comparator<Teacher> comparator) {
        List<Teacher> copy = new ArrayList<>(teachers);
        copy.sort(comparator);
        return copy;
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException("Demo check failed: " + message);
        }
    }

    private void begin(String concept) {
        section++;
        System.out.println();
        System.out.println("---- [" + String.format("%2d", section) + "/30] " + concept + " ----");
    }

    private static void banner(String text) {
        String line = "=".repeat(text.length() + 4);
        System.out.println(line);
        System.out.println("  " + text);
        System.out.println(line);
    }

    private static void say(String text) {
        System.out.println("   " + text);
    }
}
