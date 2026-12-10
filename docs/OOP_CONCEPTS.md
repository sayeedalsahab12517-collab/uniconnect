# OOP concepts: where to find each one

Every concept of the course checklist is tagged in the code with a one-line comment of the form
`// OOP[Concept]: what is shown here`, placed directly above the code that demonstrates it.
To grade quickly, open the file in the table and jump to the line number (the tag is on that line, the
code starts on the next one). `scripts/verify_oop_tags.py` checks this table against the real code, and
`scripts/generate_oop_concepts.py` rebuilds it after the code changes.

Source root: `src/main/java`. All 166 tags: `grep -rn "OOP\[" src/main/java`.

| Concept | File | Class/method | Line | One-sentence explanation |
|---|---|---|---|---|
| 1. Classes and objects | `src/main/java/com/uniconnect/model/Appointment.java` | Appointment | 16 | Appointment objects are created with new and combine state (status, slot) with behaviour (approve, cancel). |
| 1. Classes and objects | `src/main/java/com/uniconnect/model/Course.java` | Course | 12 | A plain class modelling one real-world thing, created with new. |
| 2. Encapsulation | `src/main/java/com/uniconnect/model/TimeRange.java` | TimeRange | 13 | Immutable value-like class, all fields private final and no setters. |
| 2. Encapsulation | `src/main/java/com/uniconnect/model/User.java` | User (field or statement) | 15 | Private fields, only reachable through getters and validated setters. |
| 2. Encapsulation | `src/main/java/com/uniconnect/model/User.java` | User.setName() | 123 | Setter validates its input before storing it. |
| 3. Inheritance | `src/main/java/com/uniconnect/exception/ValidationException.java` | ValidationException | 10 | Unchecked exception inheriting the code handling of UniConnectException. |
| 3. Inheritance | `src/main/java/com/uniconnect/model/AppointmentNotification.java` | AppointmentNotification | 9 | Notification hierarchy, three subclasses extend the abstract base. |
| 3. Inheritance | `src/main/java/com/uniconnect/model/HeadOfDepartment.java` | HeadOfDepartment | 6 | Multilevel inheritance User -> Teacher -> HeadOfDepartment. |
| 4. Polymorphism-Overriding | `src/main/java/com/uniconnect/model/Admin.java` | Admin.getRoleLabel() | 20 | Admin gives its own answer to the abstract getRoleLabel() and getDashboardSummary(). |
| 4. Polymorphism-Overriding | `src/main/java/com/uniconnect/model/AppointmentNotification.java` | AppointmentNotification.render() | 41 | Each Notification subclass renders itself differently. |
| 4. Polymorphism-Overriding | `src/main/java/com/uniconnect/model/Student.java` | Student.getRoleLabel() | 89 | Student gives its own body to the abstract getRoleLabel(). |
| 5. Polymorphism-Overloading | `src/main/java/com/uniconnect/service/DirectoryService.java` | DirectoryService.searchTeachers() | 69 | Three searchTeachers versions with different parameter lists. |
| 5. Polymorphism-Overloading | `src/main/java/com/uniconnect/service/TeacherSearchStrategies.java` | TeacherSearchStrategies.searchTeachers() | 70 | Three searchTeachers methods with different parameter lists. |
| 6. Runtime Polymorphism | `src/main/java/com/uniconnect/model/Department.java` | Department.for() | 175 | Teacher references hold Teacher and HeadOfDepartment objects, the overridden method of the real class runs. |
| 6. Runtime Polymorphism | `src/main/java/com/uniconnect/repository/JdbcNotificationRepository.java` | JdbcNotificationRepository.switch() | 108 | The method returns the parent type Notification, each case builds a different child. |
| 6. Runtime Polymorphism | `src/main/java/com/uniconnect/service/AppContext.java` | AppContext (field or statement) | 49 | Variables use the interface types; the Jdbc objects are chosen only here and the services call their overridden methods. |
| 7. Abstraction | `src/main/java/com/uniconnect/demo/InMemoryStores.java` | MapRepository | 45 | Abstract class that implements the shared part of Repository<T> and leaves the setter of the id abstract. |
| 7. Abstraction | `src/main/java/com/uniconnect/exception/UniConnectException.java` | UniConnectException | 7 | Abstract exception base class that cannot be thrown directly. |
| 7. Abstraction | `src/main/java/com/uniconnect/model/Notification.java` | Notification | 13 | Abstract class with abstract methods (render, getKind, getRelatedId) and shared concrete state. |
| 8. Interfaces | `src/main/java/com/uniconnect/interfaces/Identifiable.java` | Identifiable | 6 | Small interface implemented by many unrelated classes. |
| 8. Interfaces | `src/main/java/com/uniconnect/interfaces/Notifiable.java` | Notifiable.isUrgent() | 27 | Default method with a ready-made behaviour. |
| 8. Interfaces | `src/main/java/com/uniconnect/model/Notification.java` | Notification | 14 | Implements both Notifiable and Identifiable. |
| 9. Constructors | `src/main/java/com/uniconnect/exception/UniConnectException.java` | UniConnectException.UniConnectException() | 20 | Parameterized constructor that forwards to super(...). |
| 9. Constructors | `src/main/java/com/uniconnect/exception/ValidationException.java` | ValidationException.this() | 26 | This(...) chaining to the full constructor. |
| 9. Constructors | `src/main/java/com/uniconnect/model/Department.java` | Department.Department() | 27 | Default (no-argument) constructor chaining to the full one. |
| 10. this and super | `src/main/java/com/uniconnect/exception/UniConnectException.java` | UniConnectException.super() | 22 | Super(...) passes the message up to RuntimeException. |
| 10. this and super | `src/main/java/com/uniconnect/model/HeadOfDepartment.java` | HeadOfDepartment (field or statement) | 48 | Super.getDashboardSummary() reuses the Teacher text and extends it. |
| 10. this and super | `src/main/java/com/uniconnect/model/Student.java` | Student.super() | 28 | Super(...) runs the User constructor with the Student role. |
| 11. Static Members | `src/main/java/com/uniconnect/exception/ValidationException.java` | ValidationException.forField() | 48 | Static factory method that needs no instance. |
| 11. Static Members | `src/main/java/com/uniconnect/service/AuthService.java` | AuthService (field or statement) | 20 | One dummy hash is computed once so unknown e-mails take as long as wrong passwords. |
| 11. Static Members | `src/main/java/com/uniconnect/util/Constants.java` | Constants (field or statement) | 12 | Static final constants shared by the whole application. |
| 12. Final Keyword | `src/main/java/com/uniconnect/model/TimeRange.java` | TimeRange | 12 | Final class, immutable value object that cannot be subclassed. |
| 12. Final Keyword | `src/main/java/com/uniconnect/model/User.java` | User.getId() | 92 | Final method, subclasses may not change how ids are read. |
| 12. Final Keyword | `src/main/java/com/uniconnect/util/Constants.java` | Constants | 8 | Final class, it can never be subclassed. |
| 13. Access Modifiers | `src/main/java/com/uniconnect/model/Appointment.java` | Appointment.touch() | 290 | Package-private - only classes of the model package may stamp the update time. |
| 13. Access Modifiers | `src/main/java/com/uniconnect/model/User.java` | User.User() | 62 | Protected - only subclasses may call it. |
| 13. Access Modifiers | `src/main/java/com/uniconnect/service/Guard.java` | Guard.student() | 17 | Package-private - only the service package may use these helpers. |
| 14. Exception Handling | `src/main/java/com/uniconnect/exception/SlotAlreadyBookedException.java` | SlotAlreadyBookedException | 6 | Custom CHECKED exception, callers must catch or declare it. |
| 14. Exception Handling | `src/main/java/com/uniconnect/interfaces/Bookable.java` | Bookable.markBooked() | 22 | Throws clause declares the checked exception. |
| 14. Exception Handling | `src/main/java/com/uniconnect/model/Appointment.java` | Appointment.if() | 282 | Custom unchecked exception thrown when the state machine forbids the change. |
| 15. Packages and Imports | `src/main/java/com/uniconnect/demo/package-info.java` | package (field or statement) | 1 | Package-info.java documents the com.uniconnect.demo package, one of the eight packages of the project. |
| 15. Packages and Imports | `src/main/java/com/uniconnect/exception/package-info.java` | package (field or statement) | 1 | Package-info.java documents the com.uniconnect.exception package, one of the eight packages of the project. |
| 15. Packages and Imports | `src/main/java/com/uniconnect/interfaces/package-info.java` | package (field or statement) | 1 | Package-info.java documents the com.uniconnect.interfaces package, one of the eight packages of the project. |
| 16. Collections | `src/main/java/com/uniconnect/model/MessageThread.java` | MessageThread (field or statement) | 28 | HashSet of the user ids that still have to read the thread. |
| 16. Collections | `src/main/java/com/uniconnect/model/Teacher.java` | Teacher.slotsByDate() | 282 | TreeMap keeps the dates sorted. |
| 16. Collections | `src/main/java/com/uniconnect/repository/JdbcAppointmentRepository.java` | JdbcAppointmentRepository (field or statement) | 163 | EnumMap keeps the statuses in their declared order. |
| 17. Generics | `src/main/java/com/uniconnect/demo/InMemoryStores.java` | MapRepository | 44 | Generic base class with a bounded type parameter T extends Identifiable. |
| 17. Generics | `src/main/java/com/uniconnect/interfaces/Searchable.java` | Searchable | 14 | Generic interface, T is chosen by the implementing class. |
| 17. Generics | `src/main/java/com/uniconnect/interfaces/TransactionWork.java` | TransactionWork | 10 | Generic functional interface, the exception type E is a type parameter too. |
| 18. Enums | `src/main/java/com/uniconnect/model/AppointmentStatus.java` | AppointmentStatus | 8 | Enum with a label field, a constructor and behaviour methods that define the allowed status transitions. |
| 18. Enums | `src/main/java/com/uniconnect/model/Role.java` | Role | 9 | Enum with a field, a constructor and methods. |
| 19. Composition and Aggregation | `src/main/java/com/uniconnect/model/Department.java` | Department (field or statement) | 20 | Aggregation - teachers and courses are added to, not owned by, the department. |
| 19. Composition and Aggregation | `src/main/java/com/uniconnect/model/Teacher.java` | Teacher (field or statement) | 40 | Composition - the teacher's slots and schedule entries belong to the teacher. |
| 19. Composition and Aggregation | `src/main/java/com/uniconnect/service/DirectoryService.java` | DirectoryService (field or statement) | 148 | The teacher object owns its slots and schedule entries. |
| 20. Nested Classes | `src/main/java/com/uniconnect/demo/ConsoleDemo.java` | BookingAttempt | 646 | Private nested functional interface for an action that may throw the checked exception. |
| 20. Nested Classes | `src/main/java/com/uniconnect/demo/InMemoryStores.java` | Notifications.TransactionRunner() | 235 | Anonymous class implementing the TransactionRunner interface. |
| 20. Nested Classes | `src/main/java/com/uniconnect/model/Appointment.java` | BySlotTime | 323 | Private static nested class, needs no reference to an outer object. |
| 21. Lambdas and Streams | `src/main/java/com/uniconnect/interfaces/SearchStrategy.java` | SearchStrategy.and() | 26 | Lambda built inside a default method of a functional interface. |
| 21. Lambdas and Streams | `src/main/java/com/uniconnect/model/Teacher.java` | Teacher.availableSlots() | 263 | Stream pipeline with filter and sorted, using method references. |
| 21. Lambdas and Streams | `src/main/java/com/uniconnect/service/AnnouncementService.java` | Entry (field or statement) | 70 | Filter, sort (Comparable on Announcement) and map in one pipeline. |
| 22. Comparable and Comparator | `src/main/java/com/uniconnect/model/Appointment.java` | Appointment (field or statement) | 20 | Static Comparator constants for ordering appointments. |
| 22. Comparable and Comparator | `src/main/java/com/uniconnect/model/Teacher.java` | Teacher (field or statement) | 23 | Comparator constant sorting teachers by name. |
| 22. Comparable and Comparator | `src/main/java/com/uniconnect/model/TimeSlot.java` | TimeSlot.compareTo() | 189 | Natural ordering of slots by date and start time. |
| 23. equals hashCode toString | `src/main/java/com/uniconnect/model/TimeRange.java` | TimeRange.equals() | 74 | Equals and hashCode use the same fields. |
| 23. equals hashCode toString | `src/main/java/com/uniconnect/model/User.java` | User.equals() | 221 | Equals and hashCode both use id and email. |
| 24. instanceof and Casting | `src/main/java/com/uniconnect/model/Department.java` | Department.if() | 160 | Pattern matching narrows Teacher to HeadOfDepartment. |
| 24. instanceof and Casting | `src/main/java/com/uniconnect/model/Notification.java` | Notification.if() | 123 | Classic instanceof test followed by an explicit cast. |
| 24. instanceof and Casting | `src/main/java/com/uniconnect/model/User.java` | User.equals() | 220 | Pattern matching for instanceof binds the cast variable in one step. |
| 25. Design Patterns | `src/main/java/com/uniconnect/interfaces/AppointmentListener.java` | AppointmentListener | 8 | Observer pattern - listener side, the publisher calls it. |
| 25. Design Patterns | `src/main/java/com/uniconnect/interfaces/Repository.java` | Repository | 14 | Repository/DAO pattern hides how entities are stored. |
| 25. Design Patterns | `src/main/java/com/uniconnect/interfaces/SearchStrategy.java` | SearchStrategy | 9 | Strategy pattern - the matching rule is passed in as an object or lambda. |
| 26. SOLID | `src/main/java/com/uniconnect/demo/InMemoryStores.java` | InMemoryStores | 33 | LSP/DIP - any class implementing the repository interfaces can be plugged into the services. |
| 26. SOLID | `src/main/java/com/uniconnect/interfaces/Repository.java` | Repository | 15 | DIP - services depend on this abstraction and receive an implementation by constructor injection. |
| 26. SOLID | `src/main/java/com/uniconnect/interfaces/TransactionRunner.java` | TransactionRunner | 6 | DIP - services depend on this abstraction; the Database class (or a fake in the demo) implements it. |
| 27. Cloning and Snapshot | `src/main/java/com/uniconnect/model/AppointmentSnapshot.java` | AppointmentSnapshot | 8 | Immutable snapshot, final class, final fields, no setters. |
| 27. Cloning and Snapshot | `src/main/java/com/uniconnect/model/TimeSlot.java` | TimeSlot.clone() | 201 | Proper clone() - Cloneable, covariant return type, CloneNotSupportedException handled. |
| 28. Varargs and Switch Expressions | `src/main/java/com/uniconnect/interfaces/Bookable.java` | Bookable.isBookable() | 34 | Ternary operator choosing a text. |
| 28. Varargs and Switch Expressions | `src/main/java/com/uniconnect/model/AppointmentStatus.java` | AppointmentStatus.allowedNext() | 43 | Switch expression returning the allowed next states. |
| 28. Varargs and Switch Expressions | `src/main/java/com/uniconnect/model/Department.java` | Department.addCourses() | 121 | Varargs method taking any number of courses. |
| 29. Multithreading | `src/main/java/com/uniconnect/repository/Database.java` | Database (field or statement) | 37 | Each thread has its own transaction connection, so threads never share one. |
| 29. Multithreading | `src/main/java/com/uniconnect/service/AppointmentCompletionTask.java` | AppointmentCompletionTask | 12 | ScheduledExecutorService runs this Runnable on its own daemon thread every minute. |
| 29. Multithreading | `src/main/java/com/uniconnect/service/AppointmentService.java` | AppointmentService (field or statement) | 54 | One lock makes every booking decision run one thread at a time. |
| 30. File IO | `src/main/java/com/uniconnect/service/AppointmentService.java` | AppointmentService.try() | 307 | Try-with-resources closes the file writer even when writing fails. |
