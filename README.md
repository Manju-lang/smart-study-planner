# Smart Study Planner

A desktop **Smart Study Planner** built entirely with **Java 17 + Java Swing**. It helps a student plan subjects and assignments, decide what to study next, run focused study sessions with a real timer, and track progress through charts and a productivity score.

The application stores everything in plain CSV files under `data/`, uses only the Java standard library, and needs no database, Maven, Gradle, or internet connection.

---

## Feature Highlights

| Area | What it does |
|---|---|
| **Dashboard** | Greeting hero, open-task counts, today's study plan, upcoming deadlines, weekly study chart, overall progress donut, productivity breakdown, and reminders. |
| **Subjects** | Add, edit, search, filter by priority and delete subjects. Shows weekly target hours, colour, priority badge, task counts and logged hours. Deleting a subject warns that its tasks and sessions will also be removed. |
| **Tasks & Assignments** | Add, edit, search, filter (status, subject, priority) and delete tasks. Sortable table with overdue/today/upcoming deadline labels, priority badges, status badges and one-click row actions. |
| **Smart Study Scheduler** | Ranks open tasks with the Smart Priority Engine, explains every recommendation, shows a suggested focus duration, a daily study plan, the Study Balance Analyzer and a scoring reference. |
| **Study Session Tracker** | Live countdown timer with start, pause, resume and stop-early controls; quick durations (25/45/60/90 min) or custom 5–240 minutes; logs sessions to CSV; recent sessions list with delete; timer keeps running while browsing other pages. |
| **Progress** | Stat cards, subject completion bars, 7-day study-hours chart, 7-day tasks-completed chart, task-status donut, productivity score breakdown and Daily Goal Tracker. |
| **Notifications & Reminders** | Bell with unread count, popup list and dashboard reminder card: overdue tasks, tasks due today/soon, daily goal status and next planned study block. |
| **Profile & Settings** | Edit student name and daily goal hours, switch light/dark theme, reset demo data. Theme and profile changes are safely blocked while a study session is active. |
| **Persistence** | Four human-readable CSV files, atomic-write with retry/fallback, malformed files reported instead of overwritten. |
| **Validation** | Empty/whitespace input, out-of-range numbers, duplicates, invalid deadlines and missing references are rejected with clear messages; deletes ask for confirmation. |

---

## Quick Start (Windows)

Requirements: **JDK 17 or newer** on `PATH` (`javac`, `jar`, `java`). The project was built and tested with JDK 21 while targeting Java 17 bytecode/APIs.

```bat
cd "C:\Users\vikas\OneDrive\Documents\Default Project"
run.bat
```

Other launchers:

| Command | Purpose |
|---|---|
| `build.bat` | Compile all sources for Java 17 and build `dist\SmartStudyPlanner.jar`. |
| `test.bat` | Build, compile the self-tests and run all 13 automated test groups. |
| `run.bat` | Build and launch the GUI. |
| `init-demo.bat` | Wipe `data\` and regenerate the date-relative demo data set. |
| `run.bat --help` | Show command-line usage. |

PowerShell equivalents are in `scripts/`:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\build.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\test.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\run.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\init-demo.ps1
```

### Manual commands (any terminal)

```powershell
# 1. Compile for Java 17
$files = Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { $_.FullName }
javac --release 17 -encoding UTF-8 -d out $files

# 2. Run from classes
java -cp out smartstudyplanner.Main

# 3. Or build and run the executable JAR
jar --create --file dist\SmartStudyPlanner.jar --main-class smartstudyplanner.Main -C out .
java -jar dist\SmartStudyPlanner.jar
```

### Command-line options

| Option | Behaviour |
|---|---|
| *(no arguments)* | Launches the Swing application; creates demo data on a completely fresh install. |
| `--init-demo` | Deletes existing CSV data, writes fresh date-relative demo data and prints subject/task/session counts, then exits. |
| `--help` / `-h` | Prints usage information. |
| `-Dsmartstudyplanner.dataDir=<path>` | JVM property that stores CSV files in a different folder instead of `./data`. |

Example with a separate data folder:

```powershell
java -Dsmartstudyplanner.dataDir="C:\temp\planner-data" -jar dist\SmartStudyPlanner.jar
```

---

## Running in an IDE

The project uses a plain source layout (`src/` with package folders) and no build tool, so any Java IDE can open it directly.

### IntelliJ IDEA

1. **File → Open** and select the project folder.
2. **File → Project Structure → Project** → set **SDK** to JDK 17 or newer and **Language level** to 17.
3. **File → Project Structure → Modules → Sources** → mark `src` as **Sources** and `tests` as **Tests** (optional).
4. Open `src/smartstudyplanner/Main.java` and click **Run** next to `main`.
5. Set the working directory of the run configuration to the project root so `data/` resolves inside the project.
6. For the self-test, open `tests/smartstudyplanner/PlannerSelfTest.java` and run its `main` method.

### Eclipse

1. **File → New → Java Project**; uncheck "Use default location" and choose the project folder, or create a project and import `src` as a source folder.
2. Right-click the project → **Build Path → Configure Build Path** → **Libraries** → set a JDK 17+ **JRE System Library**.
3. Ensure `src` is the source folder (it contains `smartstudyplanner/Main.java`).
4. Right-click `Main.java` → **Run As → Java Application**.
5. In **Run Configurations → Arguments → Working directory**, choose the project root.
6. Add `tests` as a source folder or run the test class via **Run As → Java Application** after adding `tests` to the build path.

### NetBeans

1. **File → New Project → Java with Ant → Java Project with Existing Sources** (or Java Free-Form Project).
2. Point the project folder to this directory; add `src` as a source package folder.
3. Set the Java Platform to JDK 17 or newer in Project Properties → Libraries.
4. Set the project's **Run** main class to `smartstudyplanner.Main` and working directory to the project root.
5. Press **F6** to run; use `tests` as an additional source folder if you want to run `PlannerSelfTest` from the IDE.

---

## Project Structure

```
Smart Study Planner/
├── data/                               # CSV data (created/updated at runtime)
│   ├── student.csv
│   ├── subjects.csv
│   ├── tasks.csv
│   └── sessions.csv
├── docs/
│   ├── DIAGRAMS.md                     # Mermaid UML and workflow diagrams
│   ├── PROJECT_REPORT.md               # Full academic project report, test cases, viva Q&A
│   └── superpowers/plans/              # Implementation plan/checklist
├── scripts/
│   ├── build.ps1
│   ├── test.ps1
│   ├── run.ps1
│   └── init-demo.ps1
├── src/smartstudyplanner/
│   ├── Main.java                       # Entry point, CLI flags, startup error dialog
│   ├── model/                          # Domain entities and value objects
│   │   ├── BaseEntity.java             # Abstract base: id, createdAt
│   │   ├── Prioritizable.java          # Interface: getPriority, getPriorityWeight
│   │   ├── Priority.java               # HIGH / MEDIUM / LOW
│   │   ├── TaskStatus.java             # PENDING / IN_PROGRESS / COMPLETED
│   │   ├── ThemeMode.java              # LIGHT / DARK
│   │   ├── Student.java
│   │   ├── Subject.java
│   │   ├── StudyTask.java
│   │   ├── StudySession.java
│   │   ├── Recommendation.java
│   │   ├── BalanceInsight.java
│   │   ├── ScheduledBlock.java
│   │   ├── ProductivityScore.java
│   │   ├── SubjectProgress.java
│   │   └── AppNotification.java
│   ├── service/                        # Business logic
│   │   ├── PlannerContext.java         # Composition root / façade
│   │   ├── SubjectService.java
│   │   ├── TaskService.java
│   │   ├── SessionService.java
│   │   ├── StudentService.java
│   │   ├── SchedulerService.java
│   │   ├── ProgressService.java
│   │   └── DemoDataService.java
│   ├── util/                           # Persistence and helpers
│   │   ├── FileManager.java            # CSV repository with safe writes/reads
│   │   ├── CsvUtil.java                # RFC-4180-style quoting/parsing
│   │   ├── DateTimeUtil.java           # Formatting, greetings, relative days
│   │   ├── NotificationManager.java    # Reminder generation
│   │   ├── IdGenerator.java            # Next TSK-/SUB-/SES- id
│   │   ├── ValidationUtil.java         # Shared validation helpers
│   │   ├── ValidationException.java
│   │   └── DataAccessException.java
│   └── ui/
│       ├── DashboardFrame.java         # App shell, sidebar, top bar, toasts, theme switching
│       ├── DashboardPanel.java         # Dashboard page
│       ├── SubjectPanel.java           # Subjects page
│       ├── TaskPanel.java              # Tasks page
│       ├── SchedulerPanel.java         # Smart scheduler page
│       ├── StudySessionPanel.java      # Timer and session history page
│       ├── ProgressPanel.java          # Progress and analytics page
│       ├── AppPanel.java               # Abstract base for pages
│       ├── UITheme.java                # Light/dark palettes and fonts
│       ├── UIHelper.java               # Styling and layout helpers
│       ├── IconFactory.java            # Custom vector icons
│       ├── charts/                     # Custom-painted bar and donut charts
│       ├── dialogs/                    # Subject, Task and Profile modal forms
│       └── ...                         # RoundedPanel, ModernButton, Badge, StatCard, etc.
├── tests/smartstudyplanner/
│   └── PlannerSelfTest.java            # 13-group automated self-test suite
├── build.bat / test.bat / run.bat / init-demo.bat
├── README.md
├── out/                                # Compiled classes (build output)
├── out-test/                           # Compiled self-test classes
└── dist/SmartStudyPlanner.jar          # Packaged runnable JAR
```

---

## How the Smart Features Work

### 1. Smart Priority Engine

Every open task receives a transparent score; higher scores are recommended first.

| Factor | Points |
|---|---|
| Task priority | High **40**, Medium **27**, Low **14** |
| Deadline | Overdue **50 + min(10, overdue days)**; due today **40**; tomorrow **32**; in 2–3 days **24**; in 4–7 days **12**; later **4** |
| Status | In Progress **+8** (Pending +0) |
| Subject priority | High **+10**, Medium **+6**, Low **+3** |
| Study balance | Up to **+10** when the subject's last-7-day hours are below its weekly target (proportional to the shortfall) |

Ties are broken by earlier deadline, higher priority, title, then ID. Each recommendation also carries a list of human-readable reasons (for example, "High priority (+40)", "Due tomorrow (+32)", "Under-studied subject (+6.4 balance boost)").

A **recommendation** includes subject, task, rounded score, suggested focus duration and explanation reasons. "Start Session" on a recommendation opens the Study Session page prefilled with that subject and duration; the timer starts only when the student presses **Start Focus Session**.

### 2. Suggested Focus Duration

- Base by priority: High **50**, Medium **40**, Low **30** minutes.
- Urgency bonus: due today/overdue **+15**, due within 2 days **+10**, due within 5 days **+5**, otherwise **+0**.
- Capped by the task's estimate (clamped to 15–90 minutes), rounded down to a five-minute step, and constrained to **15–90 minutes**.

### 3. Study Balance Analyzer

For each subject, hours logged in the rolling seven-day window (today − 6 days through today) are compared with the subject's weekly target hours:

- Coverage ratio = actual hours ÷ weekly target hours.
- Status: **Under-studied** (ratio `< 0.75`), **Balanced** (`0.75` to `1.25`), or **Above target** (`> 1.25`).
- Subjects are ordered from least-covered to most-covered. The scheduler uses the same analysis to give under-studied subjects a score boost.

### 4. Daily Goal Tracker

Tracks today's logged study time against the student's daily goal (for example 2.0 h). It is shown in the dashboard, progress page and notifications, with remaining minutes or an "achieved" state.

### 5. Productivity Score (0–100)

| Component | Weight | Rule |
|---|---|---|
| Task completion | 40 | completed tasks ÷ all tasks |
| Daily goal adherence | 30 | average of `min(1, hours studied ÷ goal)` over the last 7 days |
| Consistency | 20 | active study days in the last 7 days ÷ 7 |
| Deadline health | 10 | share of open tasks that are not overdue (full points when nothing is open) |

### 6. Smart Suggestions / Insights

- Scheduler recommendation reasons and balance boosts.
- Balance analyzer status messages per subject.
- Dashboard greeting summary (open, due today, overdue, studied today).
- Notifications with actionable messages: overdue, due today, deadline approaching (within 3 days), goal reached/in progress, and the next planned study block.

### 7. Daily Schedule Generator

Starting from the next quarter-hour, the scheduler uses ranked recommendations once each, respects the remaining daily goal (never exceeding the goal), limits blocks to the remaining time before midnight, and drops blocks shorter than 15 minutes. If the daily goal is already met, the plan is empty and the UI explains that the goal has been reached.

---

## Data Storage

All data lives in `data/` as UTF-8 CSV files with headers. Fields containing commas, quotes or newlines are quoted per RFC 4180 conventions.

### `student.csv`

`id,name,dailyGoalHours,theme,createdAt`

Example:

```csv
id,name,dailyGoalHours,theme,createdAt
STU-001,Student,2.0,LIGHT,2026-12-15T21:00:48.932385500
```

### `subjects.csv`

`id,name,description,priority,weeklyStudyHours,colorHex,createdAt`

### `tasks.csv`

`id,subjectId,title,description,priority,deadline,status,estimatedMinutes,completedAt,createdAt`

- `priority`: `HIGH`, `MEDIUM`, `LOW`
- `status`: `PENDING`, `IN_PROGRESS`, `COMPLETED`
- `deadline`: ISO local date (`YYYY-MM-DD`)
- `completedAt`: ISO local date-time or empty for open tasks

### `sessions.csv`

`id,subjectId,startTime,endTime,plannedMinutes,durationSeconds,createdAt`

- `startTime`, `endTime`, `createdAt`: ISO local date-time (`YYYY-MM-DDTHH:MM`)
- `durationSeconds`: actual focused seconds recorded by the timer

### Persistence guarantees

- Writes go to a temporary file in the same folder first, then atomically move into place. On Windows/OneDrive where an atomic move can be temporarily locked, the `FileManager` retries and falls back to a normal replace move.
- Malformed rows, duplicate IDs, unknown subjects, bad numbers/dates or missing headers raise a `DataAccessException` with the file and line context. The app shows a startup error and **does not overwrite** the invalid file, so data is never silently lost.
- Mutations validate first and roll back the in-memory change if writing fails. Sessions and dashboard pages simply display what is on disk.
- A brand-new installation with no CSV files at all seeds the demo data automatically. If any file exists, its contents are respected.

---

## Demo Data

`init-demo.bat` (or `--init-demo`) creates a coherent, date-relative data set:

- **5 subjects**: Data Structures, Operating Systems, Database Systems, Computer Networks, Discrete Mathematics — with mixed priorities, colours and weekly targets.
- **13 tasks**: overdue, due today, due tomorrow, due within 2–9 days, plus three completed tasks. They include Pending and In Progress states and realistic estimates/descriptions.
- **13 study sessions**: distributed across the last seven days, with one session earlier today (when the current time allows).

Because dates are relative to the moment of generation, screenshots/charts and deadlines stay meaningful whenever the demo is reset. Re-run `init-demo.bat` before a demonstration or evaluation for fresh data.

> Note: the demo seeds a fixed "today" session at `now − 35 minutes` only if that time still falls on today's date. Running `--init-demo` right after midnight simply omits that session.

---

## Testing

The project uses a dependency-free self-test harness in `tests/smartstudyplanner/PlannerSelfTest.java`. It exercises models, persistence, services, algorithms and failure paths using temporary data folders, so real `data/` files are never touched.

Run:

```bat
test.bat
```

or:

```powershell
javac --release 17 -encoding UTF-8 -cp out -d out-test tests\smartstudyplanner\PlannerSelfTest.java
java -cp "out;out-test" smartstudyplanner.PlannerSelfTest
```

Expected summary:

```
[PASS] enums, dates and formatting
[PASS] model validation and status rules
[PASS] CSV quoting and malformed input
[PASS] fresh install seeds and reloads demo data
[PASS] CRUD validation, completion state and persistence
[PASS] rollback when persistence fails
[PASS] cascade subject delete and demo reset
[PASS] scheduler scoring, ranking and suggestions
[PASS] scheduler balance analysis
[PASS] daily schedule generation and bounds
[PASS] progress analytics and productivity score
[PASS] notifications for deadlines, goal and schedule
[PASS] corrupt data files are reported, not overwritten

Tests run: 13, Passed: 13, Failed: 0
```

A detailed list of manual test cases and expected results is in [docs/PROJECT_REPORT.md](docs/PROJECT_REPORT.md). The class/architecture diagrams and workflow are in [docs/DIAGRAMS.md](docs/DIAGRAMS.md).

---

## Keyboard and UX Notes

- **Enter** confirms dialogs; **Esc** closes dialogs.
- The timer continues running when navigating to another page; the running state is shown by the active timer card and remains paused/resumed from the Study Session page.
- Dark mode is persisted in `student.csv` and applied across all custom-painted components, dialogs, charts and tables.
- Deleting a subject with existing tasks/sessions shows a confirmation explaining that dependent tasks and sessions will be removed; deleting a task/session asks for confirmation.
- While a focus session is active, theme switching and profile edits are disabled with an explanatory toast so the session cannot be lost accidentally.

---

## Troubleshooting

| Problem | Solution |
|---|---|
| `javac` / `java` not recognised | Install JDK 17+ (for example Eclipse Temurin or Oracle JDK) and add its `bin` folder to `PATH`, then reopen the terminal. |
| "Smart Study Planner could not start" dialog | A CSV file is malformed. The dialog names the file; fix/remove the bad line or restore from backup. The app never overwrites invalid files automatically. |
| A file-lock or move error appears on OneDrive | Retry; `FileManager` already retries and falls back to a non-atomic replace. Pause OneDrive sync temporarily if an external process holds the CSV open. |
| Changes do not appear after editing CSVs by hand | Close the app before editing CSVs, keep headers and valid values, then relaunch. |
| Want a clean demonstration | Run `init-demo.bat`; it rebuilds `data\` from scratch. |
| Build output looks stale | Delete `out\`, `out-test\` and `dist\` and run `build.bat` again. |

---

## Academic Notes

This project was built for a Java programming / software engineering evaluation. It demonstrates:

- encapsulation (private fields, validated getters/setters, service boundaries),
- abstraction and inheritance (`BaseEntity`, `AppPanel`, `FormDialog`, custom-painted components),
- interfaces and polymorphism (`Prioritizable` with `Subject` and `StudyTask`, shared `AppPanel`/`FormDialog` base classes, custom-painted Swing components),
- exceptions and rollback (`ValidationException`, `DataAccessException`),
- collections and sorting (`List`, `Map`, `Comparator`, `LinkedHashMap`),
- file handling with `java.nio.file` and CSV escaping,
- date/time handling with `java.time` (`LocalDate`, `LocalDateTime`, `Duration`, `DayOfWeek`),
- Swing event handling and custom painting (`JPanel.paintComponent`, `JTable` renderers, timers),
- modular package organization (`model`, `service`, `util`, `ui`).

Full documentation for submission and viva preparation is in [docs/PROJECT_REPORT.md](docs/PROJECT_REPORT.md) and [docs/DIAGRAMS.md](docs/DIAGRAMS.md).
