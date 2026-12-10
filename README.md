# UniConnect

**University Faculty Communication & Appointment Management System** — OOP Lab (Java), Fall 2026.
*Connect. Communicate. Collaborate.*

Students find faculty, book consultation slots, send academic inquiries and read notices. Teachers publish slots,
approve / reject / re-schedule requests and answer inquiries. Admins manage users, departments, courses and notices.

The **OOP code is the product**: all rules live in plain Java classes (no framework annotations). The web layer is a thin
JSON adapter and the front end is plain HTML/CSS/JS with no external resources.

## Features

- Roles: Student, Teacher (and Head of Department), Admin, with role checks on every endpoint
- Faculty directory (search by name, department, day), teacher profile with class schedule and bookable slots
- Appointment workflow: PENDING → APPROVED / REJECTED / RESCHEDULE_PROPOSED → CANCELLED / COMPLETED (state machine in `AppointmentStatus`)
- Double-booking protection: service check + `ReentrantLock` + DB transaction + partial UNIQUE index
- Daily limit of 3 active appointments per student, no booking in the past
- Inquiries (message threads with replies), announcements (audience, pinned first, unread highlight, search), notifications
- CSV export of appointment history, admin activity overview
- Scheduled task marks past approved appointments COMPLETED
- Security: PBKDF2WithHmacSHA256 + random salt, HttpOnly SameSite=Lax session cookie, login rate limiting, generic login error,
  CSP `'self'`, no stack traces to clients, parameterised SQL only

## Stack

Java 17 · Maven (single module, fat JAR via maven-shade) · Javalin 6 · SQLite (sqlite-jdbc, plain JDBC) · Gson · JUnit 5 ·
vanilla HTML/CSS/JS (no CDN, no fonts or images from the internet).

## Architecture

```mermaid
flowchart LR
  B[Browser: HTML/CSS/JS] -->|JSON over HTTP| W[web: controllers, AuthMiddleware, ErrorMapper]
  W --> S[service: AppointmentService, MessageService, AnnouncementService ...]
  S --> I[interfaces: Repository&lt;T&gt;, Bookable, Searchable&lt;T&gt;, Notifiable]
  I --> R[repository: Jdbc* classes]
  R --> D[(SQLite)]
  S --> M[model: User, Teacher, Appointment ...]
  S -. events .-> O[Observer: NotificationService, AdminOverviewService]
```

Packages under `com.uniconnect`: `model`, `exception`, `interfaces`, `repository`, `service`, `web`, `util`, `demo`, plus `App.java`.
`AppContext` is the composition root (constructor injection of repository interfaces into services).

## Run locally

```bash
mvn -B clean verify          # compile, test, build target/uniconnect.jar
java -jar target/uniconnect.jar
# open http://localhost:8080
```

Environment variables: `PORT` (default 8080), `UNICONNECT_DB` (default `./data/uniconnect.db`),
`SHOW_DEMO_CREDENTIALS` (default `true`). The schema is created on first start and demo data is seeded only if the DB is empty.

### Console demo (no server, no database)

```bash
java -jar target/uniconnect.jar --demo
```

Prints a labelled walkthrough of all 30 OOP concepts using in-memory objects and exits with code 0.

### Tests and checks

```bash
mvn -B clean verify                       # JUnit 5 tests
bash scripts/smoke_test.sh                # start the JAR first; checks health, login, RBAC, booking, CSV
python3 scripts/verify_oop_tags.py        # every concept tagged, docs/OOP_CONCEPTS.md matches the code
python3 scripts/ui_check.py --base-url http://localhost:8080   # Playwright: console errors, scroll, screenshots
```

## Demo accounts

All demo accounts use the password `Demo@1234`:
`admin@uniconnect.edu`, `teacher1@uniconnect.edu` … `teacher6@uniconnect.edu`, `student1@uniconnect.edu` … `student5@uniconnect.edu`.

**Before a public deployment** set `SHOW_DEMO_CREDENTIALS=false` (hides the hint on the login page and the `/api/config` list)
and change or deactivate the demo accounts from the admin screen.

## Deploy

### Render (recommended, uses `render.yaml` and the Dockerfile)

1. Push the repository to GitHub.
2. Render → **New → Blueprint** → select the repository. Render reads `render.yaml`.
3. Keep the persistent disk (`/app/data`); the SQLite file lives there. Set `SHOW_DEMO_CREDENTIALS=false` for real use.
4. Wait for the health check `/api/health` to turn green and open the service URL.

Railway or Fly.io also work with the same Dockerfile: mount a volume at `/app/data` and set `PORT`.
**Warning:** on free tiers that sleep or have no persistent disk, the SQLite data is lost on restart — use a volume or accept the reset.

## Assumptions

- Times are server-local time; one time zone per deployment.
- Registration is open for students only; teachers and admins are created by an admin.
- Consultation slots are bookable up to 30 days ahead and shown in 30-minute blocks chosen by the teacher.
- A slot may have many historic appointments but only one active (PENDING / APPROVED / RESCHEDULE_PROPOSED) one.
- The daily limit of 3 counts PENDING and APPROVED appointments of a student on the appointment's date.
- Sessions live in memory (`SessionManager`) and are lost on restart; users simply sign in again.
- Rate limiter and sessions are per server instance (single-node deployment).

## Known limitations

Honest list of what has **not** been verified in the environment where this project was produced (Maven Central was unreachable):

- `mvn -B clean verify` and the fat JAR were **not** built or run there. All Java sources compile with `javac --release 17 -Xlint:all`
  without warnings against stand-ins for Javalin; the real Javalin 6 signatures are listed in `docs/JAVALIN_API_USED.md` for a quick check.
- 87 unit tests ran through a small stand-in JUnit runner; the 11 SQLite repository tests (`SqliteRepositoryTest`) were not executed.
  The SQL schema and the partial unique index were checked with Python's `sqlite3`.
- `scripts/smoke_test.sh` was not run against a live Java server. The browser checks ran against a mock API that follows `docs/API.md`.
- A fresh unzip-and-build with JDK 17 + Maven was not performed (sandbox JDK is 21, compiled with `--release 17`).
- Lighthouse / axe were not run; contrast and keyboard behaviour were checked by hand and by the Playwright script.
- Sessions, rate limiting and the booking lock are in-process: not suitable for multi-instance scaling.
- SQLite is a single-writer database; fine for a lab project, not for heavy load.

## Design & Animation

- Theme **Academic Professional**: navy hero areas, white cards, gold used sparingly. All colours, spacing, radii, shadows and fonts are
  CSS custom properties in `src/main/resources/public/css/theme.css`. System font stack only. One light theme (no dark mode).
- Original SVG artwork in `public/assets/img/` (campus hero, pattern, logo, favicon, empty states). No photos or third-party art.
- **Intro animation** (≈4 s): `js/intro.js` + `css/intro.css`, transform/opacity only. Skip with the button or Enter / Space / Escape.
  It plays once per browser session; use the footer link **Replay intro** to see it again. With `prefers-reduced-motion` it is a
  600 ms fade. A CSS-only fallback removes the overlay after 4.5 s even if JavaScript fails.
- **Background network** (`js/bg-network.js`): canvas, ≤30 fps, pauses when the tab is hidden or off-screen, off under reduced motion.
- To **disable the intro** permanently, make `shouldPlay()` in `public/js/intro.js` return `false` (the overlay markup lives in `public/index.html` and `app.js` depends on `UC.intro`, so keep the files).
- **Use a real campus photo:** put it at `src/main/resources/public/assets/img/campus-photo.jpg` (about 1920×1080, under 300 KB)
  and change `--img-campus` in `theme.css` (line 114) to `url("../assets/img/campus-photo.jpg")`. Make sure you own the rights to the photo.
- Accessibility: skip link, landmarks, visible focus, status badges always carry text and an icon shape, errors linked with `aria-describedby`.

## Screenshots

| Intro (2 s) | Login | Student dashboard |
|---|---|---|
| ![intro](docs/screenshots/intro-1280-2s.png) | ![login](docs/screenshots/login-1280.png) | ![student](docs/screenshots/dashboard-student-1280.png) |

| Teacher dashboard | Admin dashboard (768) | Mobile login (360) |
|---|---|---|
| ![teacher](docs/screenshots/dashboard-teacher-1280.png) | ![admin](docs/screenshots/dashboard-admin-768.png) | ![mobile](docs/screenshots/login-360.png) |

Screenshots were captured from the real front-end files served by a mock API (see Known limitations).

## Team

| Member | Student ID | Responsibility |
|---|---|---|
| _Name 1_ | _ID_ | Model & exceptions (see `docs/CLASS_OWNERSHIP.md`) |
| _Name 2_ | _ID_ | Repositories & database |
| _Name 3_ | _ID_ | Services & concurrency |
| _Name 4_ | _ID_ | Web layer & security |
| _Name 5_ | _ID_ | Front end, tests & docs |

## Documentation

`docs/UML_CLASS_DIAGRAM.md` · `docs/OOP_CONCEPTS.md` · `docs/SOLID.md` · `docs/API.md` · `docs/VIVA_GUIDE.md` ·
`docs/CLASS_OWNERSHIP.md` · `docs/JAVALIN_API_USED.md`

## OOP tag verification

Every concept is tagged in code as `// OOP[Concept]: text`. Output of `python3 scripts/verify_oop_tags.py`:

```text
Concept                             Tags
 1. Classes and objects                2  OK
 2. Encapsulation                      3  OK
 3. Inheritance                        4  OK
 4. Polymorphism-Overriding            4  OK
 5. Polymorphism-Overloading           2  OK
 6. Runtime Polymorphism               6  OK
 7. Abstraction                        4  OK
 8. Interfaces                         8  OK
 9. Constructors                       7  OK
10. this and super                     3  OK
11. Static Members                     4  OK
12. Final Keyword                      3  OK
13. Access Modifiers                   5  OK
14. Exception Handling                 9  OK
15. Packages and Imports               9  OK
16. Collections                       10  OK
17. Generics                           5  OK
18. Enums                              2  OK
19. Composition and Aggregation        4  OK
20. Nested Classes                    13  OK
21. Lambdas and Streams                8  OK
22. Comparable and Comparator          4  OK
23. equals hashCode toString           2  OK
24. instanceof and Casting             7  OK
25. Design Patterns                   13  OK
26. SOLID                             10  OK
27. Cloning and Snapshot               2  OK
28. Varargs and Switch Expressions     6  OK
29. Multithreading                     6  OK
30. File IO                            1  OK

Total tags: 166 in 71 files
PASS: all 30 OOP concepts are tagged and docs/OOP_CONCEPTS.md matches the code
```

## License

MIT — see `LICENSE`.
