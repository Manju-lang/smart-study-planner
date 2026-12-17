# Smart Study Planner Implementation Plan

> **For agentic workers:** Execute this plan task-by-task in the current session. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build a polished, fully functional Java 17 Swing desktop application called Smart Study Planner with rule-based scheduling, timer-based session tracking, progress analytics, notifications, and durable CSV persistence.

**Architecture:** A lightweight layered design. `model` holds validated domain entities and value objects; `service` holds CRUD, scheduling, progress, notification, and demo-data logic; `util` holds CSV/file persistence, validation, date helpers, and IDs; `ui` contains a custom-themed Swing dashboard, feature panels, dialogs, charts, and reusable components. `PlannerContext` wires services and owns persistence orchestration.

**Tech Stack:** Java 17+ (compiled with `--release 17`), Java Swing/AWT, Java standard library only, CSV files under `data/`.

**Spec:** The user-supplied Smart Study Planner specification in the conversation.

## Global Constraints

- Java 17 or later; no Python/JavaScript/other language for application logic.
- GUI in Java Swing; storage is file-based CSV; no external database or build tool required.
- Must compile and run from IntelliJ IDEA, Eclipse, NetBeans, and provided scripts.
- Demonstrate classes/objects, encapsulation, inheritance, polymorphism, abstraction, interfaces, collections, exception handling, file handling, java.time, event handling, and modular packages.
- No TODO comments, placeholders, or skipped required features.
- All important data persists across restarts: subjects, tasks, status, sessions, daily goal, theme.
- Validate input, confirm destructive actions, and show clear success/error feedback.

## Review Focus

- **Corrupt or partially present data files:** startup/viewing must report a clear error instead of silently overwriting user data; CSV must round-trip commas, quotes, and newlines.
- **Timer edge cases:** pause/resume, stop early, zero elapsed time, duration completion, theme change while active, navigation while running.
- **Scheduler ties and deadline edges:** overdue vs due today vs future, completed tasks excluded, under-studied subject boost, midnight rollover and goal already met.
- **Referential integrity:** deleting a subject cascades its tasks and sessions only after confirmation; adding/editing a task or session requires an existing subject.
- **Empty/duplicate states:** no subjects/tasks/sessions, duplicate subject names, invalid dates, missing IDs, rescaling charts with all-zero data.

---

### Task 1: Model and utility layer

**Files:** `src/smartstudyplanner/model/*.java`, `src/smartstudyplanner/util/{ValidationException,DataAccessException,ValidationUtil,IdGenerator,DateTimeUtil,CsvUtil}.java`

**Interfaces:**
- `Priority` (`HIGH`, `MEDIUM`, `LOW`; `label()`, `weight()`, `fromString(String)`), `TaskStatus` (`PENDING`, `IN_PROGRESS`, `COMPLETED`; `label()`, `isOpen()`, `isCompleted()`, `fromString(String)`), `ThemeMode` (`LIGHT`, `DARK`; `fromString`).
- `BaseEntity` abstract (`getId()`, `getCreatedAt()`); `Prioritizable` interface (`getPriority()`, default `getPriorityWeight()`).
- `Subject`, `StudyTask`, `StudySession`, `Student` extend `BaseEntity`; `Subject`/`StudyTask` implement `Prioritizable`; mutable entities provide `copy()` and validated setters.
- `StudyTask.changeStatus(TaskStatus, LocalDateTime)` manages `completedAt`; `isOverdue(LocalDate)`, `isDueWithin(LocalDate, int)`, `getDaysUntil(LocalDate)`.
- `ValidationUtil.requireText/requireRange/requirePattern/requireNotNull` throw `ValidationException`.
- `DateTimeUtil.parseDate("dd-MM-yyyy")`, formatting, `startOfWeek`, `greeting`.
- `CsvUtil.parse`/`escape` handle RFC-4180 quoting and embedded newlines.

- [ ] Write model enums/entities and utility validation/date/CSV classes.
- [ ] Compile: `javac --release 17 -encoding UTF-8 -d out <files>`.

### Task 2: Analysis models and stateless services

**Files:** `src/smartstudyplanner/model/{Recommendation,ScheduledBlock,BalanceInsight,AppNotification,SubjectProgress,ProductivityScore}.java`, `src/smartstudyplanner/service/{SchedulerService,ProgressService,NotificationManager}.java`

**Interfaces:**
- `SchedulerService.getRecommendations(subjects, tasks, sessions, today)` returns ranked `List<Recommendation>` excluding completed tasks.
- `SchedulerService.recommendNext(...)` returns `Optional<Recommendation>`.
- `SchedulerService.generateDailySchedule(subjects, tasks, sessions, student, from)` returns `List<ScheduledBlock>` bounded by remaining daily goal and midnight.
- `SchedulerService.analyzeBalance(subjects, sessions, today)` returns `List<BalanceInsight>` sorted by coverage ratio.
- `SchedulerService.suggestedMinutes(task, today)` returns a 5-minute increment between 15 and 90.
- Scoring rules: priority base High 40 / Medium 27 / Low 14 from `Prioritizable`; deadline overdue `50 + min(10, overdueDays)`, due today 40, tomorrow 32, 2-3 days 24, 4-7 days 12, later 4; in-progress +8; subject priority High 10 / Medium 6 / Low 3; balance boost `10 * clamp((target-actual7d)/target, 0, 1)`. Ties: deadline, priority, title.
- `ProgressService`: overall completion, status counts, overdue count, hours today/last-7-days/this-week, subject progress, daily hours array, tasks completed per day, productivity score.
- Productivity score = completion (40) + 7-day goal adherence (30) + active-day consistency (20) + deadline health (10), integers 0-100.
- `NotificationManager.buildNotifications(student, subjects, tasks, sessions, now)` returns overdue (DANGER), due within 3 days (WARNING), daily goal progress/achieved (INFO/SUCCESS), and next scheduled block (INFO).

- [ ] Write analysis models and service algorithms.
- [ ] Write temporary self-test harness covering ranking, ties, completed exclusion, under-study boost, schedule bounds, score bounds, notifications.
- [ ] Compile and run logic tests.

### Task 3: Persistence and CRUD services

**Files:** `src/smartstudyplanner/util/FileManager.java`, `src/smartstudyplanner/service/{SubjectService,TaskService,SessionService,StudentService,DemoDataService,PlannerContext}.java`

**Interfaces:**
- `FileManager(Path dataDir)` with `isFreshInstall()`, `deleteAllData()`, `loadSubjects/SaveSubjects`, `loadTasks/SaveTasks`, `loadSessions/SaveSessions`, `loadStudent/SaveStudent`; atomic writes via temp file + move; checked `DataAccessException`.
- Services store private `ArrayList`s, return copies/unmodifiable views, validate uniqueness and subject existence, save on mutation, and roll back in-memory state if saving fails.
- CRUD signatures: `add(entity)`, `update(entity)`, `delete(id)`; task/session `deleteBySubject(subjectId)`.
- `StudentService` creates/saves default student when absent (`Student`, 2.0 h, light); `updateProfile(name, goal)`, `updateTheme(mode)`.
- `PlannerContext(Path)` loads services, seeds demo data on fresh install only, exposes services plus `resetDemoData()` and `deleteSubjectCascade(id)`.
- CSV schemas: `student.csv` (id,name,dailyGoalHours,theme,createdAt); `subjects.csv` (id,name,description,priority,weeklyStudyHours,colorHex,createdAt); `tasks.csv` (id,subjectId,title,description,priority,deadline,status,estimatedMinutes,completedAt,createdAt); `sessions.csv` (id,subjectId,startTime,endTime,plannedMinutes,durationSeconds,createdAt).

- [ ] Write FileManager and CRUD services.
- [ ] Write DemoDataService seeding 5 subjects, varied tasks/statuses/deadlines, and recent sessions relative to today.
- [ ] Test persistence round-trip, duplicate/validation failures, rollback, cascade delete, reset demo.

### Task 4: Swing UI foundation

**Files:** `src/smartstudyplanner/ui/{UITheme,RoundedPanel,GradientPanel,ModernButton,RoundIconButton,Badge,IconButton,ProgressBar,IconFactory,UIHelper,BasePanel,AppPanel?}.java`, `ui/charts/{BarChartPanel,DonutChartPanel}.java`, `ui/dialogs/{SubjectDialog,TaskDialog,ProfileDialog}.java`

**Interfaces:**
- `UITheme`: light/dark palettes, fonts, `setDark(boolean)`, color accessors.
- `IconFactory.icon(Glyph, size, color)` returns vector-drawn `Icon`.
- Reusable components styled from `UITheme`; all rebuilt on theme change.
- Dialogs validate via services, show inline errors, remain open on invalid input, and expose static `open(...)` returning a result.

- [ ] Write theme, reusable widgets, icon factory, and chart components.
- [ ] Write subject/task/profile dialogs.
- [ ] Compile UI foundation.

### Task 5: Application shell and feature panels

**Files:** `src/smartstudyplanner/ui/{DashboardFrame,DashboardPanel,SubjectPanel,TaskPanel,SchedulerPanel,StudySessionPanel,ProgressPanel}.java`, `src/smartstudyplanner/Main.java`

**Interfaces:**
- `DashboardFrame` owns `PlannerContext`, sidebar, top bar, cached panels in `CardLayout`, notification popup, toast overlay, theme toggle, and `navigateTo(key)`, `openFocusSession(subjectId, minutes)`, `notifyDataChanged()`, `showSuccess/showInfo/showError`.
- `AppPanel` abstract base with `onShow()` and `refreshData()`.
- Dashboard: greeting hero, 4 stat cards, today's plan, upcoming deadlines, weekly activity chart, overall progress donut, notification summary, goal editor.
- SubjectPanel: search, priority filter, add button, responsive subject cards with weekly target vs actual, task progress, edit/delete with cascade confirmation.
- TaskPanel: search and status/subject/priority filters, styled `JTable` with badges and Edit/Delete actions, add/edit dialog, delete confirmation.
- SchedulerPanel: ranked recommendation cards with score, duration, explanation bullets, Start button; today's schedule timeline; balance analyzer; refresh button.
- StudySessionPanel: subject/duration setup, circular countdown ring, start/pause/resume/stop, auto-record at zero, early-stop recording rules, today/week/all-time stats, recent-session table with delete.
- ProgressPanel: overview cards, subject progress bars, status donut, weekly hours bar chart with goal line, weekly productivity summary.
- Main: system LAF, antialiasing hints, `--init-demo` option, clear startup error dialog.

- [ ] Write shell and panels in batches; compile after each batch.
- [ ] Add `Main`.

### Task 6: Scripts, demo data, tests, documentation

**Files:** `scripts/{build.ps1,test.ps1,run.ps1,init-demo.ps1}`, root `*.bat`, `tests/smartstudyplanner/PlannerSelfTest.java`, `README.md`, `docs/PROJECT_REPORT.md`, `docs/DIAGRAMS.md` (text/Mermaid UML, workflow), `data/*.csv` generated from fresh demo seed.

- [ ] Add build/test/run scripts and verify with Java 21 using `--release 17`.
- [ ] Run full self-test suite; fix all failures.
- [ ] Generate demo `data/` with `--init-demo`.
- [ ] Launch GUI and visually inspect screenshots; fix layout/paint issues; verify both themes and major navigation.
- [ ] Write README and project report covering abstract, problem statement, system/software requirements, modules, architecture/workflow, UML, test cases, IDE run instructions, viva Q&A.
- [ ] Final compile, tests, jar build, and manual verification checklist.
