# Viva guide

Each member owns one slice (see `CLASS_OWNERSHIP.md`). For every area: the classes you must know, then 8 likely
questions with short model answers. A "Where is X in the code?" index is at the end. Every OOP idea is tagged in the
code as `// OOP[Concept]: ...`; `OOP_CONCEPTS.md` lists them with file and line.

---

## Member 1: Authentication, user roles, student management

**Classes owned:** `User`, `Student`, `Admin`, `Role`, `UserFactory`, `AuthService`, `UserService`, `SessionManager`,
`PasswordHasher`, `Validator`, `LoginRateLimiter`, `UserRepository`/`JdbcUserRepository`, `AuthController`, `AuthMiddleware`.

1. **Why is `User` abstract?** A plain "user" never exists on its own; it is always a student, teacher or admin. The abstract
   class holds shared state (id, name, email, hash, role) and declares `getDashboardSummary()` and `getRoleLabel()` that every
   subclass must implement.
2. **Where do you use runtime polymorphism?** A `List<User>` holds `Student`, `Teacher`, `HeadOfDepartment` and `Admin` objects;
   calling `getRoleLabel()` runs the overridden method of the real object. `UserService.listUsers` and the console demo show it.
3. **How are passwords stored?** `PasswordHasher` uses PBKDF2WithHmacSHA256 with a random 16-byte salt per user and many
   iterations, stored as `pbkdf2$iterations$salt$hash`. Verification recomputes the hash and compares in constant time.
   Plain text is never stored or logged.
4. **What is the Factory pattern here?** `UserFactory.create(role, ...)` hides which subclass is built (and hashes the password).
   Callers say `Role.TEACHER`; the factory returns a `Teacher` or a `HeadOfDepartment`. Adding a role means changing one place.
5. **Why is `SessionManager` a Singleton?** There must be exactly one session store per server, otherwise a login created in one
   object would be unknown to another. It has a private constructor and `getInstance()`; tests use the public constructor with a fake `Clock`.
6. **How do sessions stay safe?** The token is 32 random bytes in an `HttpOnly; SameSite=Lax` cookie (`Secure` behind https).
   The server keeps the token, user id and expiry; expired sessions are removed on lookup.
7. **How does login rate limiting work?** `LoginRateLimiter` counts failures per `ip|email` key inside a time window and throws
   `RateLimitedException` (HTTP 429) after 5. It is synchronized and uses an injected `Clock`, so it is testable.
8. **Why does a wrong login give one generic message?** `InvalidLoginException` always maps to "Incorrect email or password."
   Whether the email or the password was wrong is never revealed, which prevents account enumeration.

---

## Member 2: Faculty directory, profiles, departments

**Classes owned:** `Teacher`, `HeadOfDepartment`, `Department`, `Course`, `Searchable`, `SearchStrategy`, `DirectoryService`,
`TeacherSearchStrategies`, `DepartmentRepository`/`JdbcDepartmentRepository`, `DirectoryController`.

1. **Show multilevel inheritance.** `User -> Teacher -> HeadOfDepartment`. The head overrides `getRoleLabel()` and
   `getDashboardSummary()` and keeps everything a teacher can do.
2. **What is method overloading in your code?** `searchTeachers(String)`, `searchTeachers(String, String)` and
   `searchTeachers(String, String, DayOfWeek)`: same name, different parameter lists, chosen at compile time. The controller
   calls the two- or three-argument version depending on the query string.
3. **Composition versus aggregation?** A `Teacher` owns its `TimeSlot`s and `Schedule` entries (composition: they make no sense
   without that teacher). A `Department` holds teachers (aggregation: teachers exist independently) and courses.
4. **Where is the Strategy pattern?** `SearchStrategy<Teacher>` is a one-method interface; `byName`, `byDepartment` and
   `availableOn` return lambdas, and `and(...)` combines them. The search algorithm is swapped without changing the caller.
5. **How do you sort teachers?** `Teacher.BY_NAME` is a `Comparator<Teacher>`; `DirectoryService.sorted` can also sort by
   department. `Comparator` sorts by an outside rule, `Comparable` (used by `TimeSlot`) is the natural order of the class.
6. **Why does `Department.addCourses(Course...)` use varargs?** The caller can add one, several or an array of courses
   without building a list first.
7. **What do `equals` and `hashCode` do for `User`?** Two users are equal when id and email match; `hashCode` uses the same
   fields. That makes users safe as keys in `HashMap`/`HashSet`. `toString` never prints the password hash.
8. **How is the directory protected?** `DirectoryController` calls `AuthMiddleware.require(ctx)` first (signed-in users only)
   and the head-of-department change goes through `DirectoryService.setHeadOfDepartment`, which checks the actor is an admin.

---

## Member 3: Schedules, consultation hours, availability

**Classes owned:** `Schedule`, `TimeSlot`, `TimeRange`, `SlotStatus`, `Bookable`, `ScheduleService`, `TimeSlotRepository`,
`ScheduleRepository` (+ JDBC classes), `SlotAlreadyBookedException`, `ScheduleController`.

1. **Why is `TimeRange` immutable?** All fields are `private final`, there are no setters and the class is `final`, so a range can
   be shared safely and used as a value (`equals`/`hashCode` compare the times).
2. **Which interfaces does `TimeSlot` implement?** `Identifiable`, `Bookable` and `Comparable<TimeSlot>`: one class, several
   contracts. `Bookable` has abstract methods plus a `default` helper method.
3. **Why is `SlotAlreadyBookedException` checked?** Double booking is an expected business outcome, not a bug. A checked exception
   forces every caller (`book`, `approve`, the repository) to handle it; the web layer turns it into HTTP 409.
4. **How are overlapping slots prevented?** `ScheduleService.addSlot` compares `TimeRange.overlaps` against the teacher's other
   slots of that date. Touching ranges (10:00-10:30 and 10:30-11:00) do not overlap.
5. **What does `clone()` do for `TimeSlot`?** It returns an independent copy (`Cloneable`). Changing the copy's status does not
   change the original, which the proposal flow relies on.
6. **Can a teacher delete a booked slot?** No. `ScheduleService.deleteSlot` refuses when an active appointment exists
   (HTTP 409), so students never lose an approved time.
7. **What validation protects slot input?** `Validator.timeRange` (end after start), date parsing in `Req.date`, ownership checks
   (a teacher can only touch their own slots) and the service layer's role guard.
8. **How is "free on Monday" computed?** `Teacher.hasClassFreeSlotOn(day)` streams the teacher's bookable slots on that weekday
   and keeps those that do not overlap a class `Schedule` entry of the same day (lambdas and the Stream API).

---

## Member 4: Appointment booking, approval, communication

**Classes owned:** `Appointment`, `AppointmentStatus`, `AppointmentSnapshot`, `AppointmentEvent`, `Message`, `MessageThread`,
`AppointmentService`, `AppointmentCompletionTask`, `MessageService`, repositories, `IllegalStatusTransitionException`,
`AppointmentController`, `MessageController`.

1. **Explain the status state machine.** `AppointmentStatus` declares which transitions are legal: PENDING -> APPROVED,
   REJECTED, RESCHEDULE_PROPOSED, CANCELLED; APPROVED -> CANCELLED, COMPLETED; RESCHEDULE_PROPOSED -> APPROVED or CANCELLED.
   `Appointment` methods call `canTransitionTo` and throw `IllegalStatusTransitionException` otherwise (REJECTED -> APPROVED fails).
2. **How is double booking prevented?** Three layers: `AppointmentService` checks the slot inside a `ReentrantLock`; the booking runs
   in a database transaction; and the SQLite partial `UNIQUE` index `uq_one_active_per_slot` rejects a second active appointment
   for the same slot even if the code were bypassed.
3. **Why a lock AND a database constraint?** The lock is fast and protects one server process; the constraint protects the data
   itself (several servers, a bug, manual SQL). Defence in depth.
4. **What is the Observer pattern here?** `AppointmentService` publishes an `AppointmentEvent` to `AppointmentEventPublisher`.
   `NotificationService` and `AdminOverviewService` are listeners. The service does not know who listens, so notifications are
   created without the booking code mentioning them.
5. **What is `AppointmentSnapshot`?** An immutable copy of an appointment at one moment (status, names, times). Events carry the
   snapshot so listeners cannot change the live object. It demonstrates immutable value objects and defensive copying.
6. **How does the daily limit work?** `Constants.MAX_ACTIVE_APPOINTMENTS_PER_DAY = 3` (a `static final`). `book` counts the
   student's PENDING/APPROVED/RESCHEDULE_PROPOSED appointments on the slot's date and throws `ValidationException` at 3.
7. **How are past appointments completed?** `AppointmentCompletionTask` runs on a `ScheduledExecutorService` (daemon thread) and
   calls `completePastAppointments`, which moves APPROVED appointments whose slot ended to COMPLETED.
8. **How is the CSV export written?** `AppointmentService.writeCsv` writes to a `java.io.Writer` with try-with-resources
   (`BufferedWriter`), escaping commas and quotes; the controller streams the string as a download. Students get their own rows,
   teachers get theirs.

---

## Member 5: Administration, notifications, integration, testing

**Classes owned:** `Notification` family, `Notifiable`, `NotificationFactory`, `NotificationService`, `Announcement`, `Audience`,
`AnnouncementService`, `AdminOverviewService`, `DashboardService`, `AppContext`, `Database`, `Schema`, `DemoDataSeeder`,
`WebServer`, `ErrorMapper`, `SecurityHeaders`, `ConsoleDemo`, all tests and scripts.

1. **How is the notification hierarchy built?** Abstract `Notification implements Notifiable`; `AppointmentNotification`,
   `AnnouncementNotification` and `SystemNotification` override `render()` and `getKind()`. A `List<Notification>` is rendered
   polymorphically.
2. **What does `AppContext` do?** It is the composition root: the only class that creates the JDBC repositories and wires them
   into services (constructor injection) and subscribes the listeners. Everything else receives its dependencies.
3. **How do the layers stay separate?** Controllers parse and call a service; services hold business rules and know only
   repository interfaces; repositories hold SQL. The `model` package has no SQL and no JSON.
4. **How does the global error handler work?** Custom exceptions extend `UniConnectException` (code + message). `ErrorMapper`
   maps each type to a status (400, 401, 403, 404, 409, 429) and returns `{error:{code,message,fields}}`. Unexpected errors are
   logged server-side and the client only sees a generic 500 message: no stack traces.
5. **Which security headers are sent?** `Content-Security-Policy` with only `'self'`, `X-Content-Type-Options: nosniff`,
   `X-Frame-Options: DENY`, `Referrer-Policy`, `Permissions-Policy`. The frontend never uses `innerHTML` with user text.
6. **How are announcements targeted?** `Audience` (ALL, STUDENTS, TEACHERS, DEPARTMENT) has the rule in `Announcement.isVisibleTo`.
   `AnnouncementService` also creates an `AnnouncementNotification` for each matching user. Only admins can pin.
7. **How do you test concurrency?** `AppointmentServiceTest.twoThreadsBookingTheSameSlotGiveExactlyOneWinner` starts several
   threads behind a `CountDownLatch`; exactly one booking succeeds and the others get `SlotAlreadyBookedException`.
8. **What does `--demo` do?** `App --demo` runs `ConsoleDemo`: a numbered walkthrough of all 30 concepts using in-memory
   repositories (no server, no database), ending with exit code 0. It is the fallback for the presentation.

---

## Where is X in the code?

| Looking for | Go to |
|---|---|
| Abstract class with abstract methods | `model/User.java` (`getDashboardSummary`, `getRoleLabel`), `model/Notification.java` |
| Multilevel inheritance | `model/HeadOfDepartment.java` |
| Overriding / `render()` | `model/AppointmentNotification.java`, `AnnouncementNotification.java`, `SystemNotification.java` |
| Overloading | `service/DirectoryService.java` and `service/TeacherSearchStrategies.java` (`searchTeachers`) |
| Copy constructor | `model/Teacher.java` (`Teacher(Teacher other)`), `model/HeadOfDepartment.java` |
| `this(...)` / `super(...)` chaining | `model/Student.java`, `model/Teacher.java`, `exception/UniConnectException.java` |
| Static block / static counter | `util/IdGenerator.java`, `util/Constants.java` |
| `final` class, method, variable | `util/Constants.java`, `model/TimeRange.java`, `model/User.java` |
| Checked / unchecked exceptions | `exception/` (all), `web/ErrorMapper.java` |
| Multi-catch, finally | `util/PasswordHasher.java`, `service/AppointmentService.java` |
| Generics | `interfaces/Repository.java`, `interfaces/Searchable.java`, `model/Result.java`, `demo/InMemoryStores.java` |
| Enums with fields/methods | `model/AppointmentStatus.java`, `model/Role.java`, `model/Audience.java` |
| Inner / nested / anonymous classes | `model/MessageThread.java` (iterator), `model/Appointment.java` (comparators), `demo/InMemoryStores.java` |
| Comparable / Comparator | `model/TimeSlot.java`, `model/Teacher.java` (`BY_NAME`), `model/Appointment.java` |
| Singleton | `service/SessionManager.java` |
| Factory | `service/UserFactory.java`, `service/NotificationFactory.java` |
| Observer | `service/AppointmentEventPublisher.java`, `interfaces/AppointmentListener.java`, `service/NotificationService.java` |
| Strategy | `interfaces/SearchStrategy.java`, `service/TeacherSearchStrategies.java` |
| Repository / DAO | `repository/*Repository.java` and `Jdbc*Repository.java` |
| Snapshot / clone | `model/AppointmentSnapshot.java`, `model/TimeSlot.java` (`clone`) |
| Lock and scheduled task | `service/AppointmentService.java` (`ReentrantLock`), `service/AppointmentCompletionTask.java` |
| File I/O (CSV) | `service/AppointmentService.java` (`writeCsv`, `exportCsvToFile`) |
| Varargs | `model/Department.java` (`addCourses`), `util/Validator.java` (`requireAll`) |
| Double-booking DB guard | `repository/Schema.java` (`uq_one_active_per_slot`) |
| SOLID explanation | `docs/SOLID.md` |
