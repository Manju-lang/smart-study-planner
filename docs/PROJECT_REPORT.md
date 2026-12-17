# Smart Study Planner

## Project Report

**Course / Subject:** Java Programming / Software Engineering Project Work
**Academic Year:** 2026–27

| | |
|---|---|
| **Student Name** | ______________________________ |
| **Roll Number / Enrollment No.** | ______________________________ |
| **Class / Division** | ______________________________ |
| **Guide / Faculty** | ______________________________ |
| **Date of Submission** | ______________________________ |

---

## Abstract

Students often juggle multiple subjects, assignments and deadlines without a clear idea of what to study next or how much time they have actually invested in each subject. **Smart Study Planner** is a desktop application written in **Java 17 using Java Swing** that addresses this problem with a clean dashboard, task and subject management, a transparent smart scheduling engine, a real focus-session timer and visual progress analytics.

The application uses a layered architecture: an immutable-style domain model (`model`), a business-logic service layer (`service`), file-based persistence and utilities (`util`), and a custom-painted Swing user interface (`ui`). All data is stored locally in four CSV files (`student.csv`, `subjects.csv`, `tasks.csv`, `sessions.csv`), so the project is completely self-contained and runs without a database, server, Maven, Gradle or third-party libraries.

The smart features are deterministic and explainable: a weighted **Smart Priority Engine** ranks open tasks using task priority, deadline urgency, in-progress status, subject priority and a study-balance boost; a **Study Balance Analyzer** compares each subject's recent study hours against its weekly target; a **Daily Goal Tracker** monitors daily study time; a **Productivity Score** combines completion, goal adherence, consistency and deadline health; and contextual **notifications and suggestions** guide the student. A focus timer with start, pause, resume and stop-early controls logs actual sessions and feeds the analytics.

The project is verified by a dependency-free self-test suite of 13 test groups that covers validation, CSV handling, persistence, rollback, cascade deletion, scheduling, balance analysis, schedule generation, progress analytics, notifications and corrupt-file protection. All 13 test groups pass, and the GUI was smoke-tested for all pages, both themes, dialogs, timer flows and confirmation dialogs.

---

## 1. Problem Statement

Managing study time for multiple courses is difficult for several reasons:

1. **No clear priority:** Students see a long list of assignments but cannot easily tell which task deserves attention first. A task that is overdue, high-priority and part of an under-studied subject should rank above a low-priority task due next week.
2. **Unbalanced effort:** Students tend to study subjects they enjoy or find easy, while a high-credit or difficult subject may quietly fall behind its weekly target.
3. **Poor visibility of time:** Without tracking actual focused study time, students overestimate how much they have studied and under-plan their day.
4. **No feedback loop:** Traditional to-do lists do not show whether the daily goal was met, how consistent the student has been, or how deadlines are trending.
5. **Tool overload and privacy:** Many study apps require an online account, a subscription, or a database setup, which is unnecessary for a single student's personal planning.

Smart Study Planner solves these issues with a single offline desktop application that is easy to run, produces clear explanations for its recommendations, and gives the student an honest view of progress.

---

## 2. Objectives

1. Provide a clean, modern desktop dashboard showing today's status at a glance.
2. Allow complete management (add, edit, search, filter, delete) of subjects, tasks and study sessions.
3. Rank tasks with an explainable Smart Priority Engine instead of a hidden black box.
4. Detect subjects that receive less study time than their weekly target and reflect that in recommendations.
5. Track daily study time against a configurable daily goal.
6. Provide a real focus timer with start, pause, resume, auto-finish and stop-early behaviour.
7. Visualise progress with charts, completion percentages and a composite productivity score.
8. Persist all data safely in human-readable CSV files, protecting against corruption and partial writes.
9. Demonstrate core Java concepts: encapsulation, inheritance, abstraction, interfaces and polymorphism, collections, exception handling, file handling, date/time API, event handling and modular packages.
10. Provide a self-contained, IDE-friendly project with automated tests, build scripts, documentation and viva preparation material.

---

## 3. Scope

### In scope

- Single-user, single-machine desktop application.
- Subject management, task/assignment management, study session tracking.
- Offline CSV persistence under a configurable data folder.
- Smart recommendations, balance analysis, daily schedule, notifications and analytics.
- Light and dark theme with persistence.
- Demo data generation for first launch and for reset.
- Java 17 standard library only; runnable via scripts or any Java IDE.

### Out of scope (for this version)

- Multi-user accounts, login and cloud synchronisation.
- Client–server or web/mobile interface.
- Automatic import from a college ERP/LMS.
- Spaced-repetition flashcards, file attachments or note-taking.
- Database engines such as MySQL/SQLite (the architecture keeps persistence isolated in `FileManager`, so a database could replace CSV in a future version).

---

## 4. Requirements

### 4.1 Functional Requirements

| ID | Requirement |
|---|---|
| FR-01 | The system shall show a dashboard with greeting, open/due/overdue task summary, today's study plan, upcoming deadlines, weekly activity chart, overall progress, productivity breakdown and reminders. |
| FR-02 | The system shall let the user add a subject with unique name, description, priority, weekly study target (0.5–60 h) and colour. |
| FR-03 | The system shall let the user edit and delete subjects, confirming deletion and warning that related tasks and sessions will also be removed. |
| FR-04 | The system shall let the user add a task linked to an existing subject with title, description, priority, deadline, initial status and estimated minutes (15–480). |
| FR-05 | The system shall let the user edit tasks, change status (Pending / In Progress / Completed), search and filter tasks by status, subject and priority, and delete tasks with confirmation. |
| FR-06 | Completing a task shall record a completion timestamp; reopening it shall clear the timestamp. |
| FR-07 | The scheduler shall rank open tasks with the weighted Smart Priority Engine and show the score and explanation for each recommendation. |
| FR-08 | The scheduler shall suggest a focused duration (15–90 minutes in 5-minute steps) for each recommendation. |
| FR-09 | The scheduler shall display a Study Balance Analyzer comparing each subject's last-7-day hours with its weekly target. |
| FR-10 | The scheduler shall generate Today's Plan starting at the next quarter-hour, without exceeding the remaining daily goal or crossing midnight. |
| FR-11 | The user shall be able to start a focus session for a chosen subject and duration (5–240 min presets/custom), pause, resume, and stop early. |
| FR-12 | At zero remaining time, the session shall be saved automatically; stopping before 60 seconds shall ask to discard (nothing saved); stopping at/after 60 seconds shall ask to save the partial session. |
| FR-13 | The session page shall show Study Summary (today/week/all-time hours, sessions, daily goal progress) and Recent Sessions with delete option. |
| FR-14 | The Progress page shall display summary statistics, subject completion, 7-day study hours, 7-day tasks completed, task-status donut, productivity breakdown and Daily Goal Tracker. |
| FR-15 | The notification bell and dashboard reminders shall show overdue, due-today and due-soon tasks, daily goal status and the next planned study block, with a count badge. |
| FR-16 | The user shall be able to edit profile name (2–50 chars) and daily goal (0.5–16 h), switch light/dark theme and reset demo data. |
| FR-17 | Theme and profile changes shall be blocked while a focus session is active, with an explanatory message. |
| FR-18 | All data shall persist across restarts in CSV files, and malformed data shall be reported and never silently overwritten. |
| FR-19 | The app shall provide `--init-demo` and `--help` command-line flags and generate date-relative demo data. |

### 4.2 Non-Functional Requirements

| Category | Requirement |
|---|---|
| **Usability** | Modern card-based UI, clear typography, consistent colour-coded badges, empty states, tooltips, success/error toasts, confirmation dialogs and responsive layout with scrolling and a minimum window size. |
| **Reliability / Data integrity** | Validation before mutation; in-memory rollback when a write fails; atomic file replacement with retry/fallback; corrupt CSV files cause an explicit startup error, not data loss. |
| **Performance** | All operations run on small in-memory lists; page loads, filtering, scoring and repainting are effectively instantaneous for typical personal datasets. |
| **Portability** | Pure Java 17 standard library; runs on Windows, Linux and macOS anywhere a JDK is available; no native dependencies. |
| **Maintainability** | Layered packages, small focused classes, meaningful names, Javadoc-style comments on public contracts, no TODOs or placeholders. |
| **Testability** | Services accept a data directory through `PlannerContext`/`FileManager`; `PlannerSelfTest` uses temporary folders and never touches real data. |
| **Offline / Privacy** | No network calls; all data stays on the student's computer. |

### 4.3 Hardware and Software Requirements

| Item | Minimum |
|---|---|
| Processor | Any x86-64 / ARM processor capable of running a modern JDK |
| RAM | 512 MB free (1 GB+ recommended) |
| Display | 1366 × 768 or higher; window minimum is 1060 × 700 |
| OS | Windows 10/11, Linux or macOS with a graphical desktop |
| JDK | **JDK 17 or newer** (developed and tested with JDK 21, compiling with `--release 17`) |
| Build tools | None beyond the JDK (`javac`, `jar`, `java`) and PowerShell for the optional helper scripts |

---

## 5. Technology Stack and Java Concepts

| Technology / Concept | Where it is used |
|---|---|
| **Java 17** | `switch` expressions, records not required, text blocks not needed; compiled with `javac --release 17`. |
| **Java Swing / AWT** | `JFrame`, `JPanel`, `JDialog`, `JTable`, `JComboBox`, `JSpinner`, `javax.swing.Timer`, `CardLayout`, `BoxLayout`, `GridBagLayout`, custom `paintComponent`, `RenderingHints`, `Graphics2D`, `Robot`/screenshots only in temporary testing. |
| **Encapsulation** | Private fields with validated setters/getters in `Student`, `Subject`, `StudyTask`, `StudySession`; services hide list mutation and persistence details. |
| **Abstraction** | Abstract `BaseEntity`, abstract `AppPanel`, abstract `FormDialog`; value objects such as `Recommendation`, `BalanceInsight`. |
| **Inheritance** | `Student`, `Subject`, `StudyTask`, `StudySession` extend `BaseEntity`; pages extend `AppPanel`; dialogs extend `FormDialog`; custom widgets extend `JPanel`/`JButton`. |
| **Interfaces / Polymorphism** | `Prioritizable` implemented by `Subject` and `StudyTask`; `SchedulerService.priorityBase(Prioritizable)` handles both uniformly. |
| **Collections** | `List`, `ArrayList`, `Map`, `LinkedHashMap`, `Comparator` chains, `Collections` utilities, defensive copy views. |
| **Exceptions** | Checked `ValidationException` for bad input; checked `DataAccessException` for file/format problems; rollback with `try/catch` in services. |
| **File handling** | `java.nio.file.Path`, `Files`, `StandardCopyOption`, UTF-8 `BufferedWriter`/`Files.write`, temp file + move, directory creation, cleanup in `finally`. |
| **`java.time`** | `LocalDate`, `LocalDateTime`, `Duration`, `ChronoUnit`, `DateTimeFormatter`, rolling 7-day windows, quarter-hour rounding. |
| **Event handling** | Action listeners for buttons, item listeners for filters/combos, `javax.swing.Timer` ticks, keyboard bindings (`ESC` closes dialogs, `Enter` confirms), `WindowAdapter`/component listeners for layout. |
| **Custom painting** | Rounded cards, gradient hero, progress bars, bar chart, donut chart, timer ring, vector icons in `IconFactory`, custom combo/spinner arrows. |
| **Modular packages** | `smartstudyplanner`, `.model`, `.service`, `.util`, `.ui`, `.ui.charts`, `.ui.dialogs`. |

---

## 6. System Architecture

Smart Study Planner follows a **layered architecture** with a composition root.

```
┌───────────────────────────────────────────────────────────────────┐
│ Presentation layer — smartstudyplanner.ui / ui.dialogs / charts   │
│  DashboardFrame · six AppPanel pages · dialogs · charts · widgets │
└──────────────────────────────┬────────────────────────────────────┘
                               │ calls
┌──────────────────────────────▼────────────────────────────────────┐
│ Service layer — smartstudyplanner.service                         │
│  PlannerContext (facade) · Subject/Task/Session/Student services  │
│  SchedulerService · ProgressService · DemoDataService             │
└───────────────┬───────────────────────────────┬───────────────────┘
                │ persists via                  │ uses
┌───────────────▼────────────────┐  ┌───────────▼───────────────────┐
│ Persistence — util.FileManager │  │ Utilities — CsvUtil,          │
│  CSV load/save, atomic move,   │  │ DateTimeUtil, NotificationManager│
│  validation of file contents   │  │ ValidationUtil, IdGenerator   │
└───────────────┬────────────────┘  └───────────────────────────────┘
                │ writes
┌───────────────▼────────────────┐
│ Model — smartstudyplanner.model│
│  Student · Subject · StudyTask · StudySession · value objects     │
└────────────────────────────────┘
```

Detailed Mermaid diagrams (domain UML, service architecture, persistence flow, UI architecture, startup flow, session sequence, scheduling activity, task state machine) are provided in [`DIAGRAMS.md`](DIAGRAMS.md).

### 6.1 Package Responsibilities

| Package | Classes | Responsibility |
|---|---|---|
| `smartstudyplanner` | `Main` | Entry point; handles `--init-demo`, `--help`; configures system look and feel and tooltips; launches GUI on the EDT; resolves data directory from `-Dsmartstudyplanner.dataDir` or `./data`; shows a startup error dialog if data cannot load. |
| `model` | `BaseEntity`, `Prioritizable`, `Priority`, `TaskStatus`, `ThemeMode`, `Student`, `Subject`, `StudyTask`, `StudySession`, `Recommendation`, `BalanceInsight`, `ScheduledBlock`, `ProductivityScore`, `SubjectProgress`, `AppNotification` | Domain data and validation; immutable value objects for computed results; no Swing or file I/O. |
| `service` | `PlannerContext`, `SubjectService`, `TaskService`, `SessionService`, `StudentService`, `SchedulerService`, `ProgressService`, `DemoDataService` | In-memory collections loaded from disk, validated CRUD, cascade deletion, scheduling, balance analysis, analytics, notifications, seeding. |
| `util` | `FileManager`, `CsvUtil`, `DateTimeUtil`, `NotificationManager`, `IdGenerator`, `ValidationUtil`, `ValidationException`, `DataAccessException` | CSV parsing/writing, safe file replacement, date formatting and helpers, reminder generation, ID generation, shared validation. |
| `ui` | `DashboardFrame`, `DashboardPanel`, `SubjectPanel`, `TaskPanel`, `SchedulerPanel`, `StudySessionPanel`, `ProgressPanel`, `AppPanel`, `UITheme`, `UIHelper`, `IconFactory`, `ModernButton`, `RoundIconButton`, `RoundedPanel`, `GradientPanel`, `ProgressBar`, `Badge`, `RoundedTextField`, `SidebarButton`, `NotificationsPopup`, `StatCard`, `TwoColumnPanel`, `StatusStyle` | Application shell, pages, theme system, reusable custom widgets and icons. |
| `ui.charts` | `BarChartPanel`, `DonutChartPanel` | Custom-painted charts with empty states and theme-aware colours. |
| `ui.dialogs` | `FormDialog`, `SubjectDialog`, `TaskDialog`, `ProfileDialog` | Modal forms with validation messages, Save/Cancel, Enter/Esc handling and reset confirmation. |

### 6.2 Key Design Decisions

- **`PlannerContext` as composition root/facade.** It owns `FileManager`, the CRUD services and stateless analysis services. Panels depend on one context object instead of wiring services themselves. Cross-service operations (`deleteSubjectCascade`, `resetDemoData`) live here.
- **Separation of UI and logic.** Panels never parse files or compute scores directly; they call services and render results. This makes the logic testable without a display and keeps UI code focused on layout and events.
- **Immutable-style value objects.** `Recommendation`, `BalanceInsight`, `ScheduledBlock`, `ProductivityScore`, `SubjectProgress` and `AppNotification` are computed results with final fields, reducing accidental state bugs.
- **Single source of truth for theme.** `UITheme` holds static palette colours and fonts. Switching theme toggles `UITheme.setDark`, updates UI defaults for standard Swing components and rebuilds the frame so every custom-painted component picks up the new palette.
- **Cached pages, persistent timer.** `DashboardFrame` creates the six `AppPanel` instances once per UI build and swaps them in a `CardLayout`. The `StudySessionPanel` and its `javax.swing.Timer` therefore keep running while the student browses other pages.
- **Explicit user feedback.** Data changes call `frame.notifyDataChanged()`; pages refresh in `onShow()`/`refreshData()`. Toasts (`showSuccess`, `showInfo`, `showError`) confirm actions and explain blocked operations.
- **Defensive persistence.** Services mutate the in-memory list, attempt to save, and roll back on failure. On load, malformed data fails fast with filename and detail instead of being replaced by defaults.

---

## 7. Data Model

### 7.1 Persistent Entities

| Entity | Key Fields | Validation / Notes |
|---|---|---|
| `Student` | `id`, `name`, `dailyGoalHours`, `theme`, `createdAt` | Name 2–50 chars; goal 0.5–16.0 h; theme `LIGHT`/`DARK`. Exactly one student record. |
| `Subject` | `id`, `name`, `description`, `priority`, `weeklyStudyHours`, `colorHex`, `createdAt` | Name 2–60 chars, unique (case-insensitive via service); description ≤300 chars; priority enum; weekly hours 0.5–60.0; colour matches `#RRGGBB`. Implements `Prioritizable`. |
| `StudyTask` | `id`, `subjectId`, `title`, `description`, `priority`, `deadline`, `status`, `estimatedMinutes`, `completedAt`, `createdAt` | Title 3–80 chars; description ≤500 chars; deadline required ISO date; estimate 15–480 min; subject must exist; `completedAt` set only for Completed; status transitions managed by `changeStatus`. Implements `Prioritizable`. |
| `StudySession` | `id`, `subjectId`, `startTime`, `endTime`, `plannedMinutes`, `durationSeconds`, `createdAt` | Subject must exist; end not before start; planned 1–720 min; recorded duration 1–43,200 s (12 h). Created by the timer or demo seeding. |

### 7.2 CSV File Formats

All files are UTF-8 with a header row. Fields are escaped by `CsvUtil` when they contain commas, double quotes or line breaks (RFC-4180 style, quotes doubled inside quotes).

| File | Header |
|---|---|
| `data/student.csv` | `id,name,dailyGoalHours,theme,createdAt` |
| `data/subjects.csv` | `id,name,description,priority,weeklyStudyHours,colorHex,createdAt` |
| `data/tasks.csv` | `id,subjectId,title,description,priority,deadline,status,estimatedMinutes,completedAt,createdAt` |
| `data/sessions.csv` | `id,subjectId,startTime,endTime,plannedMinutes,durationSeconds,createdAt` |

Format conventions:

- Dates: `YYYY-MM-DD`. Date-times: ISO local date-time, e.g. `2026-12-15T18:45` (a `createdAt` may include fractional seconds).
- Optional `completedAt` is empty for Pending/In Progress tasks.
- Enums are stored by constant name (`HIGH`, `PENDING`, `LIGHT` …).

### 7.3 Data Integrity Rules

1. **Header and row validation:** missing/wrong header, wrong column count, invalid enum/number/date/colour, duplicate IDs, duplicate student rows, or tasks/sessions referencing a missing subject all produce `DataAccessException` identifying the file and row.
2. **No silent overwrite:** if loading fails, `PlannerContext` construction fails; the GUI shows a startup dialog naming the data folder and asking the user to fix/remove the invalid CSV. No file is rewritten.
3. **Safe saves:** `FileManager.writeRecords` writes to a temporary file in the same directory, then attempts an atomic move. If the atomic move fails for a transient reason (for example OneDrive/Windows briefly locking the target), it retries up to four times, then falls back to a non-atomic `REPLACE_EXISTING` move with retries. If every attempt fails, the temporary file is removed and `DataAccessException` is thrown.
4. **Rollback:** services keep the previous list state (or remove/restore the changed element) when a save fails, so the UI's in-memory state remains consistent with disk.
5. **Fresh-install detection:** demo data is seeded only when all four CSV files are absent. If a user deliberately deletes one file, loading fails with a clear error instead of silently recreating or discarding the remaining files.

---

## 8. Module Descriptions

### 8.1 Dashboard

- **Hero banner:** time-of-day greeting, student name, open/due-today/overdue counts, today's studied hours versus daily goal, and "Plan my day" / "Start focus" shortcuts.
- **Stat cards:** subjects count, open tasks, completed tasks and weekly study progress.
- **Today's Study Plan:** scheduled blocks for the rest of today from the scheduler, with time ranges, subject, task and duration.
- **Upcoming Deadlines:** nearest open tasks sorted by deadline, with "View all" navigation.
- **Weekly Study Activity:** custom bar chart of hours per day for the last seven days.
- **Overall Progress:** donut of task completion plus daily goal bar and active-days summary.
- **Productivity Score:** total score and the four weighted components.
- **Reminders:** first three notifications with a badge and a hint pointing to the full bell popup.

### 8.2 Subjects

- Toolbar with search field and priority filter; grid of subject cards showing colour accent, priority badge, description, weekly target, task counts and logged hours.
- **Add / Edit** through `SubjectDialog` with inline validation messages: name length/uniqueness, optional description, priority, weekly hours range and colour selection.
- **Delete** requires confirmation. The dialog warns that the subject's tasks and study sessions will also be deleted (cascade via `PlannerContext.deleteSubjectCascade`). Deletion is refused while a study session is active, to protect the running session.

### 8.3 Tasks & Assignments

- Toolbar with search, status filter, subject filter and priority filter; shows filtered count out of total.
- Sortable `JTable` with custom renderers:
  - **Task** cell: bold title + estimated time and optional description snippet.
  - **Subject** name (from a subject lookup map).
  - **Priority** badge with colour (High red, Medium amber, Low blue/teal).
  - **Deadline** with relative label (overdue, Today, Tomorrow, In N days) and formatted date.
  - **Status** badge (Pending, In Progress, Completed).
  - **Actions**: Edit and Delete buttons in each row; double-clicking a row also edits.
- `TaskDialog` provides subject combo (Add is blocked when no subjects exist), title, description, priority, deadline date spinner/fields, status and estimated minutes. On save, `TaskService` validates subject existence and normalizes completion time.
- Deleting a task asks for confirmation.

### 8.4 Smart Study Scheduler

- **Top strip:** explanation and Recalculate button (recomputes from latest data).
- **Recommendation cards:** rank tile, match score badge, subject and task details, deadline/priority pills, suggested focus duration pill, explanation chips from the priority engine, and a **Start Session** button that opens the Study Session page prefilled for that subject/duration.
- **Today's Plan:** scheduled blocks from the daily schedule generator, with start/end time, subject, task and reason.
- **Study Balance Analyzer:** each subject's actual last-7-day hours versus weekly target with a progress bar and status badge.
- **How Scoring Works:** a concise reference table of the priority weights so the student understands the ranking.

### 8.5 Study Session

- **Setup card:** subject combo, quick duration chips (25/45/60/90 minutes), custom `JSpinner` (5–240), dynamic summary text ("Focus on X for N minutes; ends around HH:mm") and Start Focus Session button.
- **Active timer:** custom `TimerRing` circular countdown with subject name, planned duration, start time and remaining time. Controls: Pause/Resume and Stop Early.
  - Timer ticks every second via `javax.swing.Timer`; `sessionActive` flag is shared through `isSessionActive()`.
  - At zero, the planned session is saved automatically, a success toast is shown, data is refreshed and the view returns to setup.
  - Stop Early before 60 seconds asks to discard (nothing saved). At/after 60 seconds it asks to save the partial session (recorded seconds saved).
  - Trying to switch theme or open profile while active shows an explanatory info toast and does nothing.
- **Study Summary card:** today, this week, all-time hours, session count, daily goal progress bar, active-days note.
- **Recent Sessions:** list of logged sessions with subject colour dot, date/time, duration vs planned, Complete badge and a delete button (with confirmation).

### 8.6 Progress

- Four stat cards: overall completion, total study hours, active days (last 7) and productivity score.
- **Subject Progress:** per-subject completion bars with completed/total tasks and study hours.
- **Weekly Study Hours:** bar chart over the last 7 days with daily goal target line.
- **Weekly Tasks Completed:** bar chart of tasks completed per day over the last 7 days.
- **Task Status donut:** counts and percentages for Pending, In Progress and Completed with legend.
- **Productivity Breakdown:** points for each of the four components out of its maximum.
- **Daily Goal Tracker:** today's hours vs goal, remaining minutes or goal-achieved message, 7-day adherence summary.

### 8.7 Notifications and Reminders

`NotificationManager.buildNotifications(student, subjects, tasks, sessions, now)` builds a prioritised list:

| Trigger | Level | Category |
|---|---|---|
| Open task with deadline before today | DANGER | Deadline — "Overdue: <title>" with overdue days |
| Open task due today | WARNING | Deadline — "Due today: <title>" |
| Open task due in 1 to `DUE_SOON_DAYS` (3) days | WARNING | Deadline approaching |
| Today's study time ≥ daily goal | SUCCESS | Goal — "Daily goal reached" |
| Today's study time below goal | INFO | Goal — remaining time message |
| A daily schedule block exists | INFO | Schedule — next block time, subject, task and total planned blocks |

The bell in the top bar shows a count badge and opens `NotificationsPopup` (scrollable cards, refresh on open, close on ESC/click-away). The dashboard "Reminders" card shows the first three notifications plus a count of additional ones.

### 8.8 Profile, Theme, and Demo Data

- Profile card in the sidebar opens `ProfileDialog`: edit name and daily goal (validated), save or cancel, or choose **Reset demo data** (confirmation required).
- Theme toggle switches Light/Dark, saves `ThemeMode` in `student.csv`, updates `UITheme`, rebuilds the entire frame and shows a success toast.
- Both profile opening and theme switching are guarded by `StudySessionPanel.isSessionActive()`.
- Demo reset calls `PlannerContext.resetDemoData()`: deletes the four CSV files, reloads empty services and reseeds date-relative demo data.

---

## 9. Algorithms in Detail

### 9.1 Smart Priority Engine

For each open task whose subject exists:

```
score = priorityBase(task)
      + deadlineUrgency(task.deadline, today)
      + (task.status == IN_PROGRESS ? 8 : 0)
      + subjectPriorityPoints(subject.priority)
      + balanceBoost(subject, balance)

priorityBase:        High 40 | Medium 27 | Low 14   (via Prioritizable)
deadlineUrgency:     overdue: 50 + min(10, overdueDays)
                     due today: 40
                     due tomorrow: 32
                     days 2..3: 24
                     days 4..7: 12
                     later: 4
subjectPriority:     High 10 | Medium 6 | Low 3
balanceBoost:        shortfallRatio = clamp((target - actual) / target, 0, 1)
                     boost = 10 * shortfallRatio  (added only if >= 0.05)
```

The score is rounded to one decimal. Recommendations are sorted by score descending, then earlier deadline, then priority (High first), then title (case-insensitive) and finally ID for deterministic tie-breaking. Each recommendation stores a list of explanation strings such as:

- "High priority task (+40)"
- "Due tomorrow — make steady progress now (+32)"
- "Already in progress — finish the momentum (+8)"
- "Database Systems is a medium-priority subject (+6)"
- "Database Systems has received only 0.5 h of its 2.5 h weekly target (+8.0 balance boost)"

`priorityBase(Prioritizable item)` computes `14 + (weight - 1) * 13`, which yields 40, 27 and 14 for weights 3, 2 and 1. A future prioritizable type would automatically receive the same rule.

### 9.2 Suggested Focus Duration

```
base  = HIGH ? 50 : MEDIUM ? 40 : 30
boost = daysUntilDeadline <= 0 ? 15
      : daysUntilDeadline <= 2 ? 10
      : daysUntilDeadline <= 5 ? 5 : 0
cap   = clamp(task.estimatedMinutes, 15, 90)
raw   = min(base + boost, cap)
result = clamp(floorToMultipleOf5(raw), 15, 90)
```

Examples: a High task due today with estimate 90 → min(65, 90) = 65 → 65 min. The same task with estimate 40 → 40 min. A Low task due in 9 days with estimate 40 → 30 min.

### 9.3 Study Balance Analyzer

For each subject:

- `actualHours` = sum of `durationSeconds / 3600.0` for sessions whose start date is between `today − 6 days` and `today` inclusive.
- `coverageRatio = actualHours / weeklyStudyHours` (0 if target ≤ 0).
- Status thresholds: `ratio < 0.75` → **Under-studied**; `ratio > 1.25` → **Above target**; otherwise **Balanced**.
- Insights are sorted by coverage ratio ascending, then subject name, so the neediest subjects appear first.

The balance boost in the priority engine uses the unclamped subject target and the same actual hours, giving up to 10 points to a subject with zero recent hours.

### 9.4 Daily Schedule Generation

```
if student is null or from is null → []
today = from.date
remaining = dailyGoalHours * 3600 - sum(durationSeconds of today's sessions)
if remaining <= 0 → []
remainingMinutes = ceil(remaining / 60)
recommendations = getRecommendations(...)
if recommendations empty → []
cursor = ceilToQuarterHour(from)
midnight = today + 1 day at 00:00
for each recommendation (once):
    if remainingMinutes < 15 or cursor >= midnight → stop
    untilMidnight = minutes between cursor and midnight
    if untilMidnight < 15 → stop
    minutes = min(recommendation.suggestedMinutes, remainingMinutes, untilMidnight)
    if minutes < 15 → stop
    add block(cursor, cursor + minutes, subject, task, primaryReason)
    cursor += minutes; remainingMinutes -= minutes
```

`ceilToQuarterHour(time)` removes seconds/nanoseconds and rounds up to the next 15-minute boundary (if the time is already exactly on a boundary it is kept).

### 9.5 Progress Analytics and Productivity Score

- **Overall completion** = completed tasks ÷ total tasks × 100 (0 when no tasks).
- **Study hours on a day** = sum of session `durationSeconds` on that date ÷ 3600.
- **Last-7-day hours array** = hours for `[today−6 … today]` (index 6 = today).
- **Tasks completed last 7 days** counts tasks whose `completedAt` date lies in that window.
- **Weekly study hours** = sessions from Monday of the current week through today.
- **Active days (last 7)** = number of distinct dates in that window with at least one session.
- **Subject progress** = per subject: task count, completed count, completion percentage, hours logged.
- **Productivity Score (integer 0–100)**:

```
completionPoints   = (overallCompletion / 100) * 40
adherenceSum       = Σ over last 7 days of min(1, hoursOnDay / dailyGoal)
goalPoints         = (adherenceSum / 7) * 30
consistencyPoints  = (activeDaysLast7 / 7) * 20
openTasks          = tasks not Completed
overdueOpen        = open tasks with deadline before today
deadlinePoints     = openTasks == 0 ? 10 : (1 - overdueOpen / openTasks) * 10
total              = round(completionPoints + goalPoints + consistencyPoints + deadlinePoints)
```

The score also maps to a grade label (see `ProductivityScore.getGrade()`).

### 9.6 Notifications

Notifications are generated fresh from current data each time they are displayed; nothing extra needs to be persisted. Each notification carries a level (DANGER, WARNING, SUCCESS, INFO), category ("Deadline", "Goal", "Schedule"), title, message, creation timestamp and sort order (danger first). Selection of the "next study block" reuses `SchedulerService.generateDailySchedule(...)` and takes the first block.

---

## 10. User Interface Design

### 10.1 Visual Language

- **Primary accent:** violet/indigo gradient (`#6366F1`-family) with a cyan/teal accent for highlights; semantic colours for success, warning, danger and info.
- **Light theme:** soft grey background, white cards, dark slate text.
- **Dark theme:** deep navy background, slightly lighter card surfaces, light text, muted secondary text. `UITheme.applyComponentDefaults()` themes standard Swing components (combo popups, spinners, text fields, option panes, lists, tooltips) so no white native artefacts remain.
- **Typography:** Segoe UI with graceful fallbacks to system sans-serif fonts; bold headings, muted subtitles, compact badge labels.
- **Components:** `RoundedPanel` cards with subtle borders, `GradientPanel` hero/icons, `ModernButton` variants (primary, secondary, ghost, danger, soft), circular icon buttons, pill badges, custom charts and a circular countdown ring. All icons are drawn in code by `IconFactory` (no image assets).
- **Layout:** fixed-width sidebar (248 px), top bar with page title/subtitle, date pill, notification bell and scrollable page content. `TwoColumnPanel` lays out a wide main column and a narrower side column, stacking on narrow widths. Minimum window size 1060 × 700; the frame sizes itself relative to the screen (up to 1420 × 920).

### 10.2 Navigation and Feedback

- Sidebar buttons for Dashboard, Subjects, Tasks, Smart Scheduler, Study Session and Progress; active item highlighted with an accent bar and focus outline.
- Toast notifications appear at the bottom-right for success (green check), info (blue) and error (red) events, auto-dismiss, and can be replaced by newer messages.
- Dialogs are modal, centered over the frame, close on Esc, show inline error labels for invalid input and only close on successful save.
- Destructive actions (delete subject/task/session, discard/partial-save session, reset demo data) always require confirmation.
- Empty states explain what to do next (for example "No tasks yet — add your first assignment" or "Daily goal reached").

---

## 11. Testing

### 11.1 Test Strategy

- **Automated self-tests:** `tests/smartstudyplanner/PlannerSelfTest.java` is a dependency-free test harness (`run(name, body)` with `PASS`/`FAIL`, exit code 0 only if all pass). Each test uses `Files.createTempDirectory` and cleans up afterwards, so the real `data/` folder is untouched. Tests throw `AssertionError` on mismatch via helpers `check`, `equal`, `near`, `nearArray` and `expect`.
- **Manual / GUI smoke checks:** the application was launched repeatedly on Windows with JDK 21; all six pages were captured and inspected in light and dark themes, dialogs and destructive confirmations were opened and answered, timer controls were exercised, and layout was checked at the default window size.

### 11.2 Automated Test Groups (13 groups, all passed)

| # | Group | What it verifies |
|---|---|---|
| 1 | enums, dates and formatting | Enum labels and weights (`Priority`, `TaskStatus`, `ThemeMode`), date/greeting/formatting helpers, duration formatting, quarter-hour rounding boundaries. |
| 2 | model validation and status rules | Name/title/description lengths, numeric ranges, colour pattern, null checks, `changeStatus` setting/clearing `completedAt`, `getDaysUntil`, `isOverdue`, `isDueToday`, `isDueWithin`. |
| 3 | CSV quoting and malformed input | Commas/quotes/newlines round-trip through `CsvUtil`, blank/whitespace handling and rejection of malformed rows. |
| 4 | fresh install seeds and reloads demo data | Empty directory gets demo data (5 subjects, 13 tasks, 13 sessions, default student); reloading yields identical counts; existing data is not overwritten. |
| 5 | CRUD validation, completion state and persistence | Add/update/delete subjects, tasks and sessions; duplicate names, missing subject references, invalid IDs, missing-delete rejection; task completion timestamp normalization; profile and theme update; reread from disk. |
| 6 | rollback when persistence fails | Simulates a failed save (for example directory/file locking or read-only target) and confirms service lists remain unchanged and an exception is reported. |
| 7 | cascade subject delete and demo reset | Deleting a subject removes its tasks and sessions; `resetDemoData` restores counts and defaults. |
| 8 | scheduler scoring, ranking and suggestions | Exact priority/deadline/status/subject/balance point contributions, ordering, tie-breakers, suggested durations across urgency/priority/estimate cases, explanations present. |
| 9 | scheduler balance analysis | Rolling 7-day actual hours, thresholds (under/balanced/over), ordering and shortfall hours. |
| 10 | daily schedule generation and bounds | Start at next quarter-hour, no block below 15 min, daily goal not exceeded, respects remaining goal, does not cross midnight, empty when goal met/no tasks, uses each task once. |
| 11 | progress analytics and productivity score | Overall completion, daily/weekly/total hours, 7-day arrays, tasks completed per day, active days, subject progress, subject totals and weighted score components. |
| 12 | notifications for deadlines, goal and schedule | Overdue/due-today/due-soon/deadline levels and messages, goal reached vs in-progress, next block message, ordering/priorities. |
| 13 | corrupt data files are reported, not overwritten | Malformed rows, bad numbers/dates, duplicate IDs, unknown subject references and missing headers raise `DataAccessException`; the corrupted file content stays unchanged on disk. |

**Observed test output:**

```
Tests run: 13, Passed: 13, Failed: 0
```

### 11.3 Manual / GUI Test Cases

| TC | Scenario | Steps | Expected Result | Observed |
|---|---|---|---|---|
| TC-01 | First launch with empty data folder | Delete `data/`, run the app | Demo data is created automatically; Dashboard shows 5 subjects, 13 tasks, charts and reminders. | Pass |
| TC-02 | Navigate all pages | Click each sidebar item | Correct page title/subtitle and content shown; active sidebar highlight moves; no exceptions. | Pass |
| TC-03 | Subject validation | Subjects → Add Subject → leave name empty → Add | Inline error "Subject name is required."; dialog stays open. | Pass (service validation + dialog verified) |
| TC-04 | Duplicate subject name | Add a subject named "Data Structures" | Rejected with duplicate-name message; no second record. | Pass (automated) |
| TC-05 | Add valid subject | Enter name, priority, weekly hours, colour → Add | Dialog closes, success toast, card appears and persists in `subjects.csv`. | Pass (service automated + dialog opened) |
| TC-06 | Edit subject | Subject card → Edit → change target hours → Save | Updated values shown and persisted. | Pass (automated CRUD) |
| TC-07 | Delete subject with dependents | Subject with tasks/sessions → Delete | Confirmation warning that related tasks and sessions will be deleted; after confirm, subject and dependents disappear. | Pass (automated cascade) |
| TC-08 | Add task validation | Tasks → Add Task → blank title or missing subject | Error shown; dialog stays open; Add Task disabled/blocked when no subjects exist. | Pass (automated + UI dialog) |
| TC-09 | Add valid task | Fill all fields → Add | Row appears in sorted table with badges and deadline label; saved to `tasks.csv`. | Pass (automated + UI dialog) |
| TC-10 | Task search and filters | Type in search; choose status/subject/priority | Table updates immediately; "All priorities" label is fully visible; count text updates. | Pass (GUI) |
| TC-11 | Complete task | Edit task → status Completed → Save | Status badge Completed; `completedAt` recorded; stats and productivity increase. | Pass (automated) |
| TC-12 | Delete task confirmation | Tasks → row Delete → Cancel / OK | Confirmation dialog appears; Cancel keeps task; OK removes it. | Pass (automated; confirmation pattern verified) |
| TC-13 | Scheduler ranking and explanation | Open Smart Scheduler | Recommendations sorted by score; each card shows score, reason chips and suggested focus duration. | Pass (automated + GUI) |
| TC-14 | Recalculate scheduler | Change tasks/data → Recalculate | List and Today's Plan refresh from current data. | Pass (automated + GUI) |
| TC-15 | Balance analyzer | Scheduler → balance card | Each subject shows actual vs target, bar and Under-studied/Balanced/Above target badge. | Pass (automated + GUI) |
| TC-16 | Today's Plan rules | Open Scheduler near any time of day | Blocks start at next quarter-hour; total ≤ remaining daily goal; no block crosses midnight or is under 15 minutes; empty if goal met. | Pass (automated bounds) |
| TC-17 | Start focus from scheduler | Recommendation → Start Session → Start Focus Session | Opens Study Session prefilled (subject + minutes), timer starts counting down; scheduler click alone does not start the timer. | Pass (automated + GUI) |
| TC-18 | Pause and resume timer | During active session click Pause, wait, click Resume | Countdown stops while paused and continues after resume; state buttons update. | Pass (GUI) |
| TC-19 | Navigate during active session | Start session → open Dashboard/Progress → return to Study Session | Timer keeps running; active timer view preserved. | Pass (GUI + design) |
| TC-20 | Theme/profile guard during session | Start session → click Dark mode / profile edit | Info toast explains the session must finish/stop; theme/profile unchanged. | Pass (GUI) |
| TC-21 | Stop Early < 60 seconds | Start, wait a few seconds, Stop Early | Confirmation "Discard session"; Yes discards without saving and shows info toast; No returns to timer. | Pass (GUI) |
| TC-22 | Stop Early ≥ 60 seconds | Start, wait ≥ 60 s, Stop Early → Yes | Confirmation to finish and save partial session; Yes saves recorded seconds and refreshes summary/history. | Pass (automated session rules; dialog pattern verified) |
| TC-23 | Timer reaches zero | Run a short session to completion | Session saved automatically with planned duration; success toast; summary/recent list updated. | Pass (automated logic + timer design) |
| TC-24 | Delete recent session | Recent Sessions → trash icon → No / Yes | Confirmation dialog; No keeps session; Yes removes it and updates stats. | Pass (GUI confirmation; automated delete) |
| TC-25 | Dark theme | Toggle Dark mode | Entire UI switches (sidebar, cards, tables, combos, spinner, charts, dialogs, option panes); saved in `student.csv`; persists after restart. | Pass (GUI, all pages + dialogs) |
| TC-26 | Profile edit | Profile card → edit name/goal → Save | Valid changes persist and update greeting/profile immediately; invalid goal shows inline error. | Pass (automated validation; dialog rendered) |
| TC-27 | Reset demo data | Profile → Reset demo data → confirm | Data reset to fresh date-relative demo; success toast "Fresh demo data restored."; UI rebuilt. | Pass (automated reset; UI flow verified) |
| TC-28 | Notifications | Click bell | Popup lists current notifications; badge count matches; reminder card shows top items. | Pass (GUI) |
| TC-29 | Corrupt CSV protection | Break a row in `tasks.csv`, launch app | Startup error names the problem; file content remains unchanged; no silent overwrite. | Pass (automated) |
| TC-30 | CLI flags | `--help`, `--init-demo` | Help text printed; demo data wiped and regenerated with counts printed; exit code 0. | Pass |

> Note: Test cases marked "automated" are asserted by `PlannerSelfTest`; GUI marks are from smoke testing performed on the running application. Before submission, the evaluator can execute any of these steps manually using `run.bat` and `init-demo.bat` to reset between destructive cases.

---

## 12. Build, Run, and IDE Instructions

### 12.1 Command Line (Windows)

```bat
build.bat        :: compile to out\ and create dist\SmartStudyPlanner.jar
test.bat         :: build, compile tests and run all 13 test groups
run.bat          :: build and launch GUI
init-demo.bat    :: wipe data\ and write fresh demo CSV files
```

or with PowerShell scripts:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\build.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\test.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\run.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\init-demo.ps1
```

Manual compilation:

```powershell
$files = Get-ChildItem -Recurse src -Filter *.java | ForEach-Object { $_.FullName }
javac --release 17 -encoding UTF-8 -d out $files
jar --create --file dist\SmartStudyPlanner.jar --main-class smartstudyplanner.Main -C out .
java -jar dist\SmartStudyPlanner.jar
```

### 12.2 IntelliJ IDEA

1. **File → Open** → select the project folder `Default Project`.
2. **File → Project Structure → Project**: set **SDK** to JDK 17+ (e.g., 21) and **Language level** to 17.
3. In **Modules → Sources**, mark `src` as **Sources**; optionally mark `tests` as **Tests**.
4. **Run → Edit Configurations → + → Application**:
   - Main class: `smartstudyplanner.Main`
   - Module classpath: project module (`out`/production)
   - Working directory: project root (so `data/` is `<project>/data`)
   - Optional VM options: `-Dsmartstudyplanner.dataDir=C:\temp\planner-data`
5. Click **Run**. For tests, create another Application configuration with main class `smartstudyplanner.PlannerSelfTest` and add `tests` to the module sources.

### 12.3 Eclipse

1. **File → New → Java Project**; uncheck "Use default location" and set location to the project folder (or create the project and add `src` as a source folder via **Build Path → Configure Build Path → Source**).
2. Set the **JRE System Library** to JDK 17+ (Execution Environment JavaSE-17 or an installed JDK).
3. Right-click `src/smartstudyplanner/Main.java` → **Run As → Java Application**.
4. In **Run → Run Configurations → (your run config) → Arguments → Working directory**, select the project root.
5. To run the test harness, add `tests` as a source folder (or add it to the build path), open `PlannerSelfTest.java`, and run it as a Java Application. Ensure the working directory is the project root.

### 12.4 NetBeans

1. **File → New Project → Java with Ant → Java Project with Existing Sources** (or Java Free-Form Project); choose the project folder and add `src` as a source package folder.
2. In **Project Properties → Libraries**, set Java Platform to JDK 17 or newer.
3. In **Project Properties → Run**, set Main Class to `smartstudyplanner.Main` and Working Directory to the project root.
4. Press **F6** to run. Add `tests` as an extra source folder (Project Properties → Sources) to run `PlannerSelfTest` from the IDE.

### 12.5 Command-line Options Summary

| Option | Description |
|---|---|
| `--help`, `-h` | Print usage and exit. |
| `--init-demo` | Delete existing data files, seed date-relative demo data, print counts, exit. |
| `-Dsmartstudyplanner.dataDir=<path>` | Use a different data folder (default `./data`); pass before `-jar` on the `java` command line. |

---

## 13. Sample Data

`DemoDataService` seeds realistic, date-relative data based on the moment of generation:

**Subjects**

| ID | Name | Priority | Weekly target | Colour |
|---|---|---|---|---|
| SUB-001 | Data Structures | High | 3.0 h | `#6366F1` |
| SUB-002 | Operating Systems | High | 3.0 h | `#0EA5E9` |
| SUB-003 | Database Systems | Medium | 2.5 h | `#10B981` |
| SUB-004 | Computer Networks | Medium | 1.5 h | `#F59E0B` |
| SUB-005 | Discrete Mathematics | Low | 1.0 h | `#EC4899` |

**Tasks (13):** deadlock case study (overdue, In Progress), CPU scheduling worksheet (due today, High), graph traversal assignment (due tomorrow, High, In Progress), normalization exercise (due in 2 days, High), subnetting problem set (due in 3 days, High), proof techniques worksheet (due in 4 days, Medium), SQL joins practice set (due in 5 days, Medium), balanced trees lab (due in 6 days, Medium), virtual memory summary (due in 8 days, Low), logic puzzles revision (due in 9 days, Low), plus completed tasks: hashing quiz revision, ER diagram for a library system, and OSI model flash cards. Every task has a descriptive note and a realistic estimate.

**Sessions (13):** twelve sessions spread over `today−6 … today−1` across all five subjects with realistic evening/afternoon times and durations from 20 to 55 minutes, plus one session earlier today (`now − 35 minutes`, planned 30 min) when that instant still falls on the current date. This gives meaningful weekly charts, streak/active-day counts and goal progress immediately.

**Student:** "Student", daily goal 2.0 hours, light theme, created now. Reset restores these defaults.

---

## 14. Limitations and Future Enhancements

### Current limitations

- Single-user local profile; no authentication or multi-device sync.
- CSV files are not encrypted; anyone with file access can read them.
- No recurring tasks or automatic calendar integration.
- A session is tracked only while the application is open; closing the app during an active session discards the running timer (the user is blocked from changing theme/profile, but not from closing the window).
- Timer accuracy follows Swing's one-second tick, which is appropriate for a study timer but not a stopwatch-grade measurement.
- Services are designed for use on the Swing event dispatch thread and are not thread-safe for concurrent background writers.

### Future enhancements

- Optional SQLite/JDBC persistence behind the same `FileManager` interface.
- Session recovery after a crash (periodic checkpoint of active session).
- Calendar view (week/month) and drag-and-drop study blocks.
- Pomodoro-style break reminders and sound notifications.
- Export/import (CSV/ICS/PDF report card) and backup/restore.
- Configurable scoring weights and subject-specific daily targets.
- Optional dark-mode-aware system tray icon and start-minimised behaviour.
- Unit-testing with JUnit 5 and CI workflow if external build tools are permitted.

---

## 15. Viva Voce — Questions and Answers

**Q1. Why did you choose CSV files instead of a database?**
The project requires file-based storage without an external database. CSV keeps the application zero-dependency, portable and human-readable, which is ideal for a single-student desktop tool and for demonstrating Java file I/O. Persistence is isolated in `FileManager`, so a database could be added later without changing the UI or services.

**Q2. How do you prevent data loss if the program crashes while saving?**
`FileManager` writes the complete new file to a temporary file in the same directory and then moves it over the target. The move is atomic where the file system supports it, with retries and a fallback replace move for transient locks. If saving fails, the service rolls back its in-memory change and reports a `DataAccessException`.

**Q3. What happens if a CSV file is manually corrupted?**
On startup, `FileManager` parses every row and validates headers, column counts, types, enum names, duplicate IDs and subject references. Any problem throws `DataAccessException` with file/row details. `Main` shows an error dialog, and because no write is attempted, the corrupted file is left exactly as it was, so the user can fix or restore it.

**Q4. Where is encapsulation demonstrated?**
Model classes keep fields private and validate every value in constructors and setters. Services keep their lists private and expose read-only views or copies; persistence details are private inside `FileManager` and services. Panels only call public service methods.

**Q5. Where do you use inheritance and abstraction?**
`BaseEntity` is an abstract class providing common `id` and `createdAt` for `Student`, `Subject`, `StudyTask` and `StudySession`. `AppPanel` is the abstract base for all six pages, and `FormDialog` is the abstract base for the modal forms. Custom widgets extend `JPanel` or `JButton` and override `paintComponent`.

**Q6. Where is an interface used and why?**
`Prioritizable` declares `getPriority()` and a default `getPriorityWeight()`. `Subject` and `StudyTask` implement it. `SchedulerService.priorityBase(Prioritizable)` accepts either type polymorphically, so any future prioritizable object would reuse the task priority formula without changing the scheduler.

**Q7. How is the best task to study next calculated?**
Task priority base (40/27/14) + deadline urgency (4 to 60) + 8 if In Progress + subject priority (10/6/3) + up to 10 balance boost. Highest score wins; ties go to earlier deadline, higher priority, title, then ID. Every component is listed as an explanation in the UI.

**Q8. Why give a balance boost to a subject that has been studied less?**
The goal is balanced preparation across all subjects. Hours logged in the last seven days are compared with the subject's weekly target; a subject with a large shortfall receives up to 10 extra points, enough to influence close rankings without overriding genuinely urgent high-priority work.

**Q9. How do you decide the suggested study duration?**
Base is 50/40/30 minutes for High/Medium/Low priority. Urgency adds 15/10/5/0 for deadlines today-or-overdue / within 2 days / within 5 days / later. The value is capped by the task estimate (clamped 15–90), rounded down to 5 minutes and clamped again to 15–90.

**Q10. How does the daily schedule respect the daily goal?**
It sums today's session durations, computes the remaining goal in minutes, and each block's length is the minimum of the suggested duration, remaining goal and time left until midnight. When the remaining goal is below 15 minutes or the goal is already met, no more blocks are added.

**Q11. Why start the plan at the next quarter-hour?**
It gives a clean, easy-to-read start time that never lies in the past (the rounded-up time is at or after "now"). Sessions already in progress are accounted for in today's logged time before planning.

**Q12. What is the productivity score formula?**
Completion is 40% of the score based on the overall completed/total tasks ratio. Goal adherence is 30% using the average of `min(1, hours/goal)` over the last seven days. Consistency is 20% for distinct active study days out of seven. Deadline health is 10% for the proportion of open tasks not overdue. The sum is rounded to an integer score out of 100.

**Q13. How does the timer keep running when I visit another page?**
`DashboardFrame` builds all six pages once and switches between them with `CardLayout`. The `StudySessionPanel` instance remains alive, and its `javax.swing.Timer` wakes every second on the event dispatch thread. The timer computes elapsed time from real wall-clock timestamps minus paused time, so it stays accurate even if individual ticks are delayed; returning to the Study Session page shows the same active state and ring.

**Q14. Why block theme switching and profile edits during an active session?**
Rebuilding the UI after a theme change creates new page instances, which would destroy the active `StudySessionPanel` and lose the running timer. Profile edits could also refresh panels. Rather than risk losing a session, the app explains with an info toast that the user should finish or stop the session first.

**Q15. What happens when the timer reaches zero?**
`onTick()` computes remaining seconds; at zero it stops the timer and calls `finishSession(plannedSeconds)`, which persists a `StudySession` with the planned duration, clears active state, notifies the frame, shows a success toast and refreshes the summary/history and other pages.

**Q16. What happens if the student stops early?**
If less than 60 seconds have elapsed, the app asks whether to discard the session and saves nothing on Yes. If at least 60 seconds have elapsed, it asks whether to finish and save the partial session; Yes persists the recorded seconds, while No returns to the timer.

**Q17. How are task status and completion time kept consistent?**
`StudyTask.changeStatus(newStatus, when)` sets `completedAt` when moving to Completed (if not already completed) and clears it for any open status. `TaskService` additionally normalizes completion timestamps on add/update so loaded or edited data cannot have a Completed status without a timestamp or an open status with one.

**Q18. How does deleting a subject affect its tasks and sessions?**
The UI warns the user, then calls `PlannerContext.deleteSubjectCascade(subjectId)`, which deletes the subject's tasks, then its sessions, then the subject itself. Each step is persisted through its service. While a focus session is active, subject deletion is blocked in the UI to avoid deleting the subject being timed.

**Q19. Why is `PlannerContext` used?**
It is the composition root and façade. It creates `FileManager` and all services once, triggers fresh-install seeding, and exposes higher-level operations that span services. Panels receive a single `PlannerContext` through their constructors, which reduces coupling and simplifies testing.

**Q20. How does the application handle exceptions?**
Expected user errors use `ValidationException`; file and format problems use `DataAccessException`. Services propagate them to UI handlers, which show inline dialog errors or error toasts. Startup catches exceptions and shows a clear dialog (or prints to stderr in headless mode). File resources are closed via try-with-resources and temporary files are cleaned in `finally`.

**Q21. What is the difference between `java.util.Date` and `java.time`? Why use `java.time`?**
`java.time` (`LocalDate`, `LocalDateTime`, `Duration`, `ChronoUnit`) is immutable, thread-safe, has a clearer API and avoids the legacy `Date`/`Calendar` pitfalls. Deadlines are dates, sessions are local date-times, and durations/timing use `Duration` and `ChronoUnit`.

**Q22. How does custom painting work in the charts and widgets?**
Subclasses of `JPanel` (charts, rounded cards, timer ring, gradient panel) override `paintComponent(Graphics g)`, cast to `Graphics2D`, enable antialiasing, and draw shapes, arcs, text and gradients using theme colours. `IconFactory` similarly draws vector `Icon` implementations for crisp scaling.

**Q23. How did you make dark mode apply to native-looking controls like combo boxes and spinners?**
`UITheme` sets Swing UI defaults (`UIManager.put`) for colours. In addition, `UIHelper.styleCombo` installs a custom `BasicComboBoxUI` with its own arrow button and renderer, and `styleSpinner` installs a `BasicSpinnerUI` with custom arrow buttons and preserves the spinner's increase/decrease listeners. Every custom-painted component reads colours directly from `UITheme`.

**Q24. How are unique IDs generated?**
`IdGenerator.nextId(prefix)` creates a readable identifier such as `TSK-8F3A91C2` by taking the first eight hexadecimal characters of a random `UUID`, converting them to uppercase and adding the entity prefix (`SUB`, `TSK` or `SES`). Demo data uses deterministic sequential IDs (`SUB-001`, `TSK-001`, …), which is safe because the demo always starts from an empty folder. Model constructors validate that IDs are non-empty and services reject duplicate IDs.

**Q25. How is the application tested without JUnit?**
`PlannerSelfTest` is a small, self-contained harness with functional interface `TestBody`, `run(name, body)`, assertion helpers and temp directories. It tests the same public APIs used by the UI. Avoiding external test libraries keeps the project runnable with only a JDK.

**Q26. Why `javac --release 17`?**
The `--release 17` flag compiles to Java 17 bytecode and restricts the API to Java 17's standard library, even when using a newer JDK such as 21. This guarantees the application runs on any Java 17+ runtime and avoids accidentally depending on newer APIs.

**Q27. What are the limitations of this project?**
It is single-user and local, CSV files are unencrypted, there is no cloud sync or recurring task support, and closing the window during an active session loses that running timer. Future work could add SQLite, crash recovery, calendar views and configurable scoring weights.

**Q28. Why did you keep the scheduler separate from the UI?**
Separating logic into `SchedulerService` makes scoring testable and reusable. The scheduler panel only collects data and renders `Recommendation`, `BalanceInsight`, and `ScheduledBlock` objects. This also ensures the dashboard, notifications and scheduler all share exactly the same rules.

**Q29. How does the balance analyzer order subjects?**
It sorts by coverage ratio (actual ÷ target) ascending and then by subject name, so the least-covered subject appears first. Ratios below 0.75 are Under-studied, above 1.25 are Above target, and the rest are Balanced.

**Q30. What makes the application responsive when resizing or scrolling?**
The shell uses `BorderLayout` and `BoxLayout` with a preferred-width sidebar and a `CardLayout` content area; each page uses scroll panes with `getScrollableTracksViewportWidth()` overridden where needed so cards stretch with the window width; two-column content adapts via layout helpers. The frame enforces a sensible minimum size of 1060 × 700.

---

## 16. Conclusion

Smart Study Planner meets its objective of providing a complete, offline, easy-to-use study planning desktop application using only Java 17 and Swing. It combines practical day-to-day features (subjects, tasks, focus timer, dashboard) with transparent, explainable intelligence (priority scoring, balance analysis, daily plan, productivity scoring, notifications). The layered architecture cleanly separates domain rules, services, persistence and presentation, and the 13-group self-test suite plus GUI verification provide strong evidence of correctness and robustness. The project strengthened practical skills in Java collections, custom Swing painting, event-driven programming, date/time handling, safe file persistence, validation and rollback, and technical documentation.

---

## 17. References

1. Oracle. *Java Platform, Standard Edition 17 API Specification* — `java.time`, `java.nio.file`, `javax.swing`, `java.awt`.
2. Oracle. *The Java Tutorials* — Swing, concurrency in Swing (Event Dispatch Thread), file I/O (NIO.2).
3. RFC 4180 — Common Format and MIME Type for Comma-Separated Values (CSV) Files (basis for quoting rules).
4. Gamma, Helm, Johnson, Vlissides. *Design Patterns: Elements of Reusable Object-Oriented Software* — layered architecture, composition root, value objects.
5. Project artifacts: `README.md`, `docs/DIAGRAMS.md`, `tests/smartstudyplanner/PlannerSelfTest.java`.
