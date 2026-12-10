# SOLID in UniConnect

**Single Responsibility (SRP).** Each class has one reason to change. `PasswordHasher` only hashes. `AppointmentService`
only enforces appointment rules. `JdbcAppointmentRepository` only talks SQL. `AppointmentController` only turns HTTP into a
service call and back. `ErrorMapper` is the only place that knows which exception becomes which HTTP status.

**Open/Closed (OCP).** New behaviour is added by adding classes, not editing old ones. A new notification type is one more
subclass of `Notification` plus one case in `NotificationFactory`; `NotificationService` is untouched. A new teacher search
rule is one more `SearchStrategy` lambda in `TeacherSearchStrategies`. A new reaction to an appointment event is one more
`AppointmentListener` registered in `AppContext`; `AppointmentService` never changes (Observer pattern).

**Liskov Substitution (LSP).** Any `User` subclass can stand in for `User` (`List<User>` holds students, teachers, heads and
admins and every call behaves correctly). The console demo even replaces the JDBC repositories with in-memory ones and the
same services keep working, which proves the repository implementations are substitutable.

**Interface Segregation (ISP).** Interfaces are small and focused: `Identifiable` (one method), `Bookable`, `Notifiable`,
`Searchable<T>`, `SearchStrategy<T>` (one abstract method), `AppointmentListener` (one method). Services depend on the narrow
repository interface they need (`TimeSlotRepository`, not a giant "database" object).

**Dependency Inversion (DIP).** High-level business classes depend on abstractions, never on JDBC. Look at the constructor of
`AppointmentService`: it receives `AppointmentRepository`, `TimeSlotRepository`, `UserRepository` (interfaces), a
`TransactionRunner` and a `java.time.Clock`. `AppContext` is the only class that says `new JdbcAppointmentRepository(...)`.
That is why the unit tests and the console demo run the real services without a database and with a fixed clock.
