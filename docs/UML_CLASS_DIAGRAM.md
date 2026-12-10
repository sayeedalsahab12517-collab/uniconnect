# UML class diagrams

Arrows: `<|--` inheritance, `<|..` implements, `*--` composition (parts die with the whole),
`o--` aggregation (parts live on their own), `-->` association / uses. Diagrams are Mermaid and render on GitHub.

## 1. Domain model

```mermaid
classDiagram
    direction TB
    class Identifiable {
        <<interface>>
        +getId() long
    }
    class User {
        <<abstract>>
        -long id
        -String name
        -String email
        -String passwordHash
        -Role role
        -boolean active
        +getDashboardSummary()* String
        +getRoleLabel()* String
        +matchesPassword(String) boolean
        +isHeadOfDepartment() boolean
    }
    class Student {
        -String studentId
        -String departmentCode
        -int semester
    }
    class Teacher {
        -String employeeId
        -String designation
        -String departmentCode
        -String office
        -String bio
        +BY_NAME Comparator~Teacher~
        +availableSlots() List~TimeSlot~
        +hasClassFreeSlotOn(DayOfWeek) boolean
    }
    class HeadOfDepartment
    class Admin
    class Department {
        -String code
        -String name
        +addCourses(Course...)
        +findHead() Optional~HeadOfDepartment~
    }
    class Course
    class Schedule {
        -DayOfWeek dayOfWeek
        -String courseCode
        -String room
    }
    class TimeSlot {
        -LocalDate date
        -SlotStatus status
        +markBooked()
        +release()
        +clone() TimeSlot
    }
    class TimeRange {
        <<final value class>>
        +overlaps(TimeRange) boolean
    }
    class Bookable {
        <<interface>>
        +isBookable() boolean
        +markBooked()
        +release()
    }
    class Appointment {
        -String purpose
        -AppointmentStatus status
        -String teacherNote
        +approve(LocalDateTime)
        +reject(String, LocalDateTime)
        +propose(TimeSlot, String, LocalDateTime)
        +cancel(LocalDateTime)
        +snapshot() AppointmentSnapshot
    }
    class AppointmentSnapshot {
        <<immutable>>
    }
    class MessageThread {
        -String subject
        +reply(long, String, LocalDateTime) Message
        +iterator() Iterator~Message~
    }
    class Message
    class Announcement {
        -String title
        -Audience audience
        -boolean pinned
    }
    class Notifiable {
        <<interface>>
        +render() String
        +isUrgent() boolean
    }
    class Notification {
        <<abstract>>
        +getKind()* NotificationKind
        +render()* String
    }
    class AppointmentNotification
    class AnnouncementNotification
    class SystemNotification
    class Role { <<enumeration>> }
    class AppointmentStatus {
        <<enumeration>>
        +canTransitionTo(AppointmentStatus) boolean
        +isFinal() boolean
    }
    class SlotStatus { <<enumeration>> }
    class Audience { <<enumeration>> }
    class Result~T~ {
        +ok(T) Result~T~
        +fail(String) Result~T~
    }

    Identifiable <|.. User
    User <|-- Student
    User <|-- Teacher
    User <|-- Admin
    Teacher <|-- HeadOfDepartment
    Identifiable <|.. TimeSlot
    Bookable <|.. TimeSlot
    Identifiable <|.. Appointment
    Notifiable <|.. Notification
    Identifiable <|.. Notification
    Notification <|-- AppointmentNotification
    Notification <|-- AnnouncementNotification
    Notification <|-- SystemNotification
    Teacher *-- "0..*" TimeSlot : consultation slots
    Teacher *-- "0..*" Schedule : class timetable
    Schedule *-- TimeRange
    TimeSlot *-- TimeRange
    Department o-- "0..*" Teacher
    Department *-- "0..*" Course
    Appointment --> Student
    Appointment --> Teacher
    Appointment --> TimeSlot : slot
    Appointment --> TimeSlot : proposedSlot
    Appointment --> AppointmentStatus
    Appointment ..> AppointmentSnapshot : creates
    MessageThread *-- "1..*" Message
    Announcement --> Audience
    TimeSlot --> SlotStatus
    User --> Role
```

## 2. Layers: services, repositories and patterns

```mermaid
classDiagram
    direction LR
    class Repository~T extends Identifiable~ {
        <<interface>>
        +save(T) T
        +findById(long) Optional~T~
        +findAll() List~T~
        +deleteById(long) boolean
    }
    class UserRepository { <<interface>> }
    class TimeSlotRepository { <<interface>> }
    class AppointmentRepository { <<interface>> }
    class JdbcUserRepository
    class JdbcTimeSlotRepository
    class JdbcAppointmentRepository
    class Database {
        +inTransaction(TransactionWork) T
    }
    class TransactionRunner { <<interface>> }
    class AppointmentService {
        -ReentrantLock lock
        +book(User, long, String) Appointment
        +approve(User, long) Appointment
        +reject(User, long, String) Appointment
        +cancel(User, long) Appointment
        +writeCsv(User, Writer)
    }
    class AppointmentListener {
        <<interface>>
        +onAppointmentEvent(AppointmentEvent)
    }
    class AppointmentEventPublisher {
        +subscribe(AppointmentListener)
        +publish(AppointmentEvent)
    }
    class NotificationService
    class AdminOverviewService
    class NotificationFactory { <<factory>> }
    class UserFactory { <<factory>> }
    class SessionManager {
        <<singleton>>
        +getInstance() SessionManager
    }
    class DirectoryService
    class Searchable~T~ { <<interface>> }
    class SearchStrategy~T~ { <<functional interface>> }
    class TeacherSearchStrategies
    class AppointmentCompletionTask
    class AppContext { <<composition root>> }

    Repository <|-- UserRepository
    Repository <|-- TimeSlotRepository
    Repository <|-- AppointmentRepository
    UserRepository <|.. JdbcUserRepository
    TimeSlotRepository <|.. JdbcTimeSlotRepository
    AppointmentRepository <|.. JdbcAppointmentRepository
    JdbcUserRepository --> Database
    JdbcTimeSlotRepository --> Database
    JdbcAppointmentRepository --> Database
    TransactionRunner <|.. Database
    AppointmentService --> AppointmentRepository : constructor injection
    AppointmentService --> TimeSlotRepository : constructor injection
    AppointmentService --> UserRepository : constructor injection
    AppointmentService --> TransactionRunner
    AppointmentService --> AppointmentEventPublisher : publishes events
    AppointmentListener <|.. NotificationService
    AppointmentListener <|.. AdminOverviewService
    AppointmentEventPublisher o-- "0..*" AppointmentListener : observers
    NotificationService ..> NotificationFactory : uses
    Searchable <|.. DirectoryService
    DirectoryService ..> SearchStrategy
    TeacherSearchStrategies ..> SearchStrategy : builds
    AppointmentCompletionTask --> AppointmentService
    AppContext *-- AppointmentService
    AppContext *-- DirectoryService
    AppContext *-- NotificationService
    AppContext *-- AppointmentCompletionTask
```

## 3. Exceptions

```mermaid
classDiagram
    direction TB
    class Exception
    class RuntimeException
    class SlotAlreadyBookedException { <<checked>> }
    class UniConnectException { <<abstract>> }
    Exception <|-- SlotAlreadyBookedException
    Exception <|-- RuntimeException
    RuntimeException <|-- UniConnectException
    UniConnectException <|-- ValidationException
    UniConnectException <|-- InvalidLoginException
    UniConnectException <|-- UnauthenticatedException
    UniConnectException <|-- UnauthorizedActionException
    UniConnectException <|-- NotFoundException
    UniConnectException <|-- ConflictException
    UniConnectException <|-- IllegalStatusTransitionException
    UniConnectException <|-- RateLimitedException
    UniConnectException <|-- DataAccessException
```
