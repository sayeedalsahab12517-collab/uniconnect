# UniConnect REST API

All endpoints live under `/api`, speak JSON (`Content-Type: application/json`) and use a session cookie
`UC_SESSION` (`HttpOnly; SameSite=Lax; Path=/`). Dates are ISO (`2026-12-05`), times are `HH:mm`,
timestamps are ISO-8601 local date-time (`2026-12-01T10:30:00`). IDs are numbers.

Roles: `STUDENT`, `TEACHER`, `ADMIN`. "Any" below means any signed-in user.

## Error format

Every error uses the same body and never contains a stack trace:

```json
{ "error": { "code": "VALIDATION", "message": "Please fix the highlighted fields.", "fields": { "email": "Enter a valid email address." } } }
```

| HTTP | `code` | Raised by |
|------|--------|-----------|
| 400 | `VALIDATION` | `ValidationException` (fields map is optional) |
| 401 | `UNAUTHENTICATED` / `INVALID_LOGIN` | missing session / `InvalidLoginException` (message is always generic) |
| 403 | `FORBIDDEN` | `UnauthorizedActionException` / wrong role |
| 404 | `NOT_FOUND` | `NotFoundException` |
| 409 | `SLOT_TAKEN` / `ILLEGAL_TRANSITION` / `CONFLICT` | `SlotAlreadyBookedException`, `IllegalStatusTransitionException`, duplicate e-mail |
| 429 | `RATE_LIMITED` | login rate limiter |
| 500 | `SERVER_ERROR` | anything unexpected (generic message) |

## Public

### GET /api/health
`200 {"status":"UP"}`

### GET /api/config
`200 {"showDemoCredentials":true,"demoCredentials":[{"role":"STUDENT","email":"...","password":"..."}]}`
`demoCredentials` is an empty array when `SHOW_DEMO_CREDENTIALS=false`.

## Auth

### POST /api/auth/register  (public, students only)
Request: `{"name":"Ayesha Khan","email":"ayesha@uni.edu","password":"Passw0rd!","studentId":"252-15-100","department":"CSE","semester":3}`
Response `201`: `{"user": <User>}` and a session cookie.

### POST /api/auth/login  (public, rate limited)
Request: `{"email":"student1@uniconnect.edu","password":"..."}` Response `200 {"user": <User>}` + cookie.
Failure: `401 INVALID_LOGIN` "Incorrect email or password." (same text for unknown e-mail, wrong password or inactive account).

### POST /api/auth/logout  (any)  `204`
### GET /api/auth/me  (public)  `200 {"user": <User>}`, or `200 {"user": null}` when nobody is signed in (so the browser console stays free of 401 noise)

**User object**
```json
{ "id":1, "name":"...", "email":"...", "role":"STUDENT", "roleLabel":"Student", "active":true,
  "studentId":"252-15-100", "department":"CSE", "semester":3,
  "employeeId":null, "designation":null, "office":null, "bio":null, "headOfDepartment":false }
```
Fields that do not apply to the role are `null`.

## Dashboard

### GET /api/dashboard  (any)
`200 {"summary":"<text from User.getDashboardSummary()>","roleLabel":"Student","stats":{"pending":1,"approved":2,"unreadNotifications":3,"unreadAnnouncements":1}}`
Teacher stats: `pendingRequests, approvedUpcoming, openSlots, unreadMessages`. Admin stats: `users, appointments, announcements, departments`.

## Directory and schedules

### GET /api/departments  (any)
`200 [{"id":1,"code":"CSE","name":"Computer Science & Engineering","teacherCount":3,"courses":[{"id":1,"code":"CSE201","title":"Object-Oriented Programming","creditHours":3}]}]`

### GET /api/teachers?name=&department=&day=&sort=name  (any)
`name` and `department` (code) optional, `day` optional (`MONDAY`..`SUNDAY`, teachers with a class-free consultation that day), `sort` = `name` (default) or `department`.
`200 [<TeacherSummary>]`
```json
{ "id":7,"name":"Dr. Nasrin Akter","designation":"Professor","department":"CSE","office":"Room 405","headOfDepartment":true,"openSlots":4 }
```

### GET /api/teachers/{id}  (any)
`200 { "teacher": <User>, "departmentName":"...", "schedule":[<ScheduleEntry>], "slots":[<Slot>] }`
`slots` contains only future slots of the next 30 days.

**ScheduleEntry** `{"id":3,"dayOfWeek":"MONDAY","start":"09:00","end":"10:30","courseCode":"CSE201","room":"B-302"}`
**Slot** `{"id":12,"teacherId":7,"date":"2026-12-03","start":"11:00","end":"11:30","status":"AVAILABLE"}`  (`AVAILABLE|BOOKED|BLOCKED`)

### PUT /api/teachers/me  (TEACHER)
`{"designation":"Associate Professor","office":"Room 301","bio":"..."}` -> `200 {"user": <User>}`

### Teacher slots (TEACHER, own only)
- `GET /api/teacher/slots` -> `[<Slot>]` (all, past and future)
- `POST /api/teacher/slots` `{"date":"2026-12-05","start":"10:00","end":"10:30"}` -> `201 <Slot>`
- `PUT /api/teacher/slots/{id}` same body plus optional `"status":"BLOCKED"|"AVAILABLE"` -> `200 <Slot>`
- `DELETE /api/teacher/slots/{id}` -> `204` (a slot with an APPROVED appointment cannot be deleted: `409 CONFLICT`)

### Teacher class schedule (TEACHER, own only)
- `GET /api/teacher/schedule` -> `[<ScheduleEntry>]`
- `POST /api/teacher/schedule` `{"dayOfWeek":"MONDAY","start":"09:00","end":"10:30","courseCode":"CSE201","room":"B-302"}` -> `201`
- `PUT /api/teacher/schedule/{id}` -> `200`, `DELETE /api/teacher/schedule/{id}` -> `204`

## Appointments

**Appointment object**
```json
{ "id":21,"studentId":3,"studentName":"...","teacherId":7,"teacherName":"...",
  "slot":<Slot>,"proposedSlot":null,"purpose":"Project supervision","status":"PENDING",
  "statusLabel":"Pending","teacherNote":null,"createdAt":"...","updatedAt":"..." }
```
Statuses: `PENDING, APPROVED, REJECTED, RESCHEDULE_PROPOSED, CANCELLED, COMPLETED`.

Allowed transitions: PENDING -> APPROVED | REJECTED | RESCHEDULE_PROPOSED | CANCELLED;
APPROVED -> CANCELLED | COMPLETED; RESCHEDULE_PROPOSED -> APPROVED (student accepts) | CANCELLED (student declines or cancels).
REJECTED, CANCELLED and COMPLETED are final. Anything else -> `409 ILLEGAL_TRANSITION`.

| Method + path | Role | Body | Result |
|---|---|---|---|
| `POST /api/appointments` | STUDENT | `{"slotId":12,"purpose":"..."}` | `201 <Appointment>` (`409 SLOT_TAKEN`, `400` past slot, `400` daily limit of 3) |
| `GET /api/appointments/mine?status=` | STUDENT, TEACHER | | `200 [<Appointment>]` newest first (teacher sees requests addressed to them) |
| `GET /api/appointments/{id}` | owner student / owner teacher / ADMIN | | `200 <Appointment>` |
| `POST /api/appointments/{id}/cancel` | STUDENT (owner) | | `200 <Appointment>` |
| `POST /api/appointments/{id}/approve` | TEACHER (owner) | | `200 <Appointment>` |
| `POST /api/appointments/{id}/reject` | TEACHER (owner) | `{"note":"..."}` (note required) | `200` |
| `POST /api/appointments/{id}/propose` | TEACHER (owner) | `{"slotId":15,"note":"..."}` | `200` |
| `POST /api/appointments/{id}/accept-proposal` | STUDENT (owner) | | `200` (moves booking to proposed slot, status APPROVED) |
| `POST /api/appointments/{id}/decline-proposal` | STUDENT (owner) | | `200` (status CANCELLED) |
| `GET /api/appointments/export.csv` | STUDENT, TEACHER | | `200 text/csv`, `Content-Disposition: attachment; filename="appointments.csv"` |

CSV columns: `id,student,teacher,date,start,end,purpose,status,teacherNote`.

## Messages (academic inquiries)

**Thread** `{"id":4,"studentId":3,"studentName":"...","teacherId":7,"teacherName":"...","subject":"...","unread":true,"updatedAt":"...","messages":[{"id":9,"senderId":3,"senderName":"...","body":"...","sentAt":"..."}]}`
The list endpoint returns threads with `messages` containing only the last message.

- `POST /api/messages` (STUDENT) `{"teacherId":7,"subject":"Question about the quiz","body":"..."}` -> `201 <Thread>`
- `GET /api/messages` (STUDENT, TEACHER) -> `[<Thread>]`
- `GET /api/messages/{id}` (participants) -> `<Thread>` (full, marks it read for the caller)
- `POST /api/messages/{id}/reply` (participants) `{"body":"..."}` -> `201 <Thread>`

## Announcements

**Announcement** `{"id":2,"title":"...","body":"...","authorId":1,"authorName":"...","audience":"ALL","departmentCode":null,"pinned":true,"createdAt":"...","updatedAt":"...","read":false}`
Audience values: `ALL, STUDENTS, TEACHERS, DEPARTMENT`. Pinned notices come first, then newest.

- `GET /api/announcements?q=&unreadOnly=true` (any) -> visible announcements for the caller
- `POST /api/announcements` (TEACHER, ADMIN) `{"title":"...","body":"...","audience":"DEPARTMENT","departmentCode":"CSE","pinned":false}` -> `201` (teachers may only use `STUDENTS` or `DEPARTMENT` for their own department; `403` otherwise)
- `PUT /api/announcements/{id}` (ADMIN, or the author) -> `200`
- `DELETE /api/announcements/{id}` (ADMIN, or the author) -> `204`
- `POST /api/announcements/{id}/pin` (ADMIN) `{"pinned":true}` -> `200`
- `POST /api/announcements/{id}/read` (any) -> `204`

## Notifications

- `GET /api/notifications` (any) -> `{"unread":3,"items":[{"id":5,"kind":"APPOINTMENT","title":"Appointment approved","body":"...","read":false,"createdAt":"...","rendered":"[Appointment] ..."}]}`
  `kind` is `APPOINTMENT`, `ANNOUNCEMENT` or `SYSTEM`.
- `POST /api/notifications/{id}/read` -> `204`
- `POST /api/notifications/read-all` -> `204`

## Admin (ADMIN only, everything else `403`)

- `GET /api/admin/users` -> `[<User>]`
- `POST /api/admin/users` `{"name":"...","email":"...","password":"...","role":"TEACHER","department":"CSE","employeeId":"E-100","designation":"Lecturer"}` -> `201 <User>` (students also take `studentId`, `semester`)
- `POST /api/admin/users/{id}/deactivate` and `/activate` -> `200 <User>` (an admin cannot deactivate themselves)
- `POST /api/admin/users/{id}/role` `{"role":"TEACHER"}` -> `200 <User>`
- `POST /api/admin/departments` `{"code":"BBA","name":"Business Administration"}` -> `201`; `PUT /api/admin/departments/{id}` -> `200`; `DELETE /api/admin/departments/{id}` -> `204` (`409` if it still has teachers)
- `POST /api/admin/departments/{id}/courses` `{"code":"BBA101","title":"Principles of Management","creditHours":3}` -> `201`; `DELETE /api/admin/courses/{id}` -> `204`
- `POST /api/admin/teachers/{id}/head` `{"headOfDepartment":true}` -> `200 <User>` (faculty directory management: marks the department head)
- `GET /api/admin/overview` -> 
```json
{ "users":{"total":12,"students":5,"teachers":6,"admins":1},
  "appointmentsByStatus":{"PENDING":2,"APPROVED":1,"REJECTED":0,"RESCHEDULE_PROPOSED":0,"CANCELLED":1,"COMPLETED":0},
  "announcements":4,"departments":2,
  "recentActivity":[{"when":"2026-12-01T10:30:00","text":"Appointment #21 approved"}] }
```

## Static files

`/` serves `index.html`. HTML is sent with `Cache-Control: no-cache`; files under `/css`, `/js`, `/assets` are sent with
`Cache-Control: public, max-age=31536000, immutable` and referenced with a `?v=<version>` query string.
