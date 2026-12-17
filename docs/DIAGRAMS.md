# Smart Study Planner — Diagrams

This document contains Mermaid diagrams for the project report and viva. They render on GitHub, in VS Code with a Mermaid extension, and at <https://mermaid.live>.

---

## 1. Domain Model (UML Class Diagram)

```mermaid
classDiagram
    direction LR

    class BaseEntity {
        <<abstract>>
        #String id
        #LocalDateTime createdAt
        +getId() String
        +getCreatedAt() LocalDateTime
    }

    class Prioritizable {
        <<interface>>
        +getPriority() Priority
        +getPriorityWeight() int
    }

    class Priority {
        <<enumeration>>
        HIGH
        MEDIUM
        LOW
        +getLabel() String
        +getWeight() int
    }

    class TaskStatus {
        <<enumeration>>
        PENDING
        IN_PROGRESS
        COMPLETED
        +isOpen() boolean
        +getLabel() String
    }

    class ThemeMode {
        <<enumeration>>
        LIGHT
        DARK
        +getLabel() String
    }

    class Student {
        -String name
        -double dailyGoalHours
        -ThemeMode theme
        +getName() String
        +setName(name)
        +getDailyGoalHours() double
        +setDailyGoalHours(hours)
        +getInitials() String
        +copy() Student
    }

    class Subject {
        -String name
        -String description
        -Priority priority
        -double weeklyStudyHours
        -String colorHex
        +getName() String
        +getPriority() Priority
        +getPriorityWeight() int
        +copy() Subject
    }

    class StudyTask {
        -String subjectId
        -String title
        -String description
        -Priority priority
        -LocalDate deadline
        -TaskStatus status
        -int estimatedMinutes
        -LocalDateTime completedAt
        +getPriority() Priority
        +getPriorityWeight() int
        +getDaysUntil(today) long
        +isOverdue(today) boolean
        +changeStatus(newStatus, when)
        +copy() StudyTask
    }

    class StudySession {
        -String subjectId
        -LocalDateTime startTime
        -LocalDateTime endTime
        -int plannedMinutes
        -int durationSeconds
        +getDurationMinutes() double
        +getHours() double
    }

    class Recommendation {
        -Subject subject
        -StudyTask task
        -double score
        -int suggestedMinutes
        -List~String~ explanations
        +getScore() double
        +getExplanations() List~String~
        +getPrimaryReason() String
    }

    class BalanceInsight {
        -Subject subject
        -double targetHours
        -double actualHours
        -double coverageRatio
        -Status status
        +getShortfallHours() double
        +isUnderStudied() boolean
    }

    class ScheduledBlock {
        -LocalDateTime start
        -LocalDateTime end
        -Subject subject
        -StudyTask task
        -String reason
        +getDurationMinutes() int
    }

    class ProductivityScore {
        -double completionPoints
        -double goalPoints
        -double consistencyPoints
        -double deadlinePoints
        +getScore() int
        +getGrade() String
    }

    class AppNotification {
        -Level level
        -String category
        -String title
        -String message
        -LocalDateTime createdAt
        +getSortOrder() int
    }

    BaseEntity <|-- Student
    BaseEntity <|-- Subject
    BaseEntity <|-- StudyTask
    BaseEntity <|-- StudySession

    Prioritizable <|.. Subject
    Prioritizable <|.. StudyTask

    Subject --> Priority
    StudyTask --> Priority
    StudyTask --> TaskStatus
    Student --> ThemeMode

    Subject "1" --> "0..*" StudyTask : has
    Subject "1" --> "0..*" StudySession : logged for

    Recommendation --> Subject
    Recommendation --> StudyTask
    BalanceInsight --> Subject
    ScheduledBlock --> Subject
    ScheduledBlock --> StudyTask
```

### Model notes

- `BaseEntity` is an abstract superclass shared by all persistent entities; it provides identity, creation timestamp and common equality/hash-code behaviour.
- `Subject` and `StudyTask` both implement `Prioritizable`, so `SchedulerService.priorityBase(Prioritizable)` works polymorphically on either type.
- `Priority` is an enum carrying labels and numeric weights (High = 3, Medium = 2, Low = 1).
- `TaskStatus` is an enum with an `isOpen()` helper (`PENDING` and `IN_PROGRESS` are open; `COMPLETED` is closed).
- `Recommendation`, `BalanceInsight`, `ScheduledBlock`, `ProductivityScore`, `SubjectProgress` and `AppNotification` are immutable value objects produced by services. They contain no persistence logic.

---

## 2. Service and Persistence Architecture

```mermaid
classDiagram
    direction TB

    class PlannerContext {
        -FileManager fileManager
        -SubjectService subjectService
        -TaskService taskService
        -SessionService sessionService
        -StudentService studentService
        -SchedulerService schedulerService
        -ProgressService progressService
        -NotificationManager notificationManager
        +deleteSubjectCascade(subjectId)
        +resetDemoData()
    }

    class FileManager {
        -Path dataDir
        +isFreshInstall() boolean
        +loadStudent() Student
        +loadSubjects() List~Subject~
        +loadTasks() List~StudyTask~
        +loadSessions() List~StudySession~
        +saveStudent(student)
        +saveSubjects(subjects)
        +saveTasks(tasks)
        +saveSessions(sessions)
        +deleteAllData()
        -moveIntoPlace(temp, target)
    }

    class CsvUtil {
        +escape(field) String
        +parseLine(line) List~String~
        +toLine(fields) String
    }

    class SubjectService {
        +getAll() List~Subject~
        +add(subject) Subject
        +update(subject) Subject
        +delete(id)
    }

    class TaskService {
        +getAll() List~StudyTask~
        +getBySubject(subjectId) List~StudyTask~
        +add(task) StudyTask
        +update(task) StudyTask
        +delete(id)
        +deleteBySubject(subjectId) int
    }

    class SessionService {
        +getAll() List~StudySession~
        +add(session) StudySession
        +delete(id)
        +deleteBySubject(subjectId) int
    }

    class StudentService {
        +getStudent() Student
        +updateProfile(name, dailyGoalHours) Student
        +updateTheme(theme) Student
    }

    class SchedulerService {
        +getRecommendations(subjects, tasks, sessions, student, today) List~Recommendation~
        +recommendNext(subjects, tasks, sessions, student, today) Optional~Recommendation~
        +suggestedMinutes(task, today) int
        +analyzeBalance(subjects, sessions, today) List~BalanceInsight~
        +generateDailySchedule(subjects, tasks, sessions, student, from) List~ScheduledBlock~
        +ceilToQuarterHour(time) LocalDateTime
    }

    class ProgressService {
        +getOverallCompletion(tasks) double
        +getHoursOn(sessions, day) double
        +getDailyHoursLast7Days(sessions, today) double[]
        +getTasksCompletedLast7Days(tasks, today) int[]
        +getSubjectProgress(subjects, tasks, sessions, today) List~SubjectProgress~
        +getActiveDaysLast7Days(sessions, today) int
        +calculateProductivityScore(student, subjects, tasks, sessions, today) ProductivityScore
    }

    class NotificationManager {
        +buildNotifications(student, subjects, tasks, sessions, now) List~AppNotification~
    }

    class DemoDataService {
        +seed(context)$
    }

    class DataAccessException {
        <<exception>>
    }

    class ValidationException {
        <<exception>>
    }

    PlannerContext *-- FileManager
    PlannerContext *-- SubjectService
    PlannerContext *-- TaskService
    PlannerContext *-- SessionService
    PlannerContext *-- StudentService
    PlannerContext *-- SchedulerService
    PlannerContext *-- ProgressService
    PlannerContext *-- NotificationManager

    SubjectService --> FileManager
    TaskService --> FileManager
    TaskService --> SubjectService : validates subject
    SessionService --> FileManager
    SessionService --> SubjectService : validates subject
    StudentService --> FileManager

    SchedulerService ..> TaskStatus
    NotificationManager --> SchedulerService : next block
    DemoDataService ..> PlannerContext : seeds via services

    FileManager --> CsvUtil
    FileManager ..> DataAccessException : throws
    SubjectService ..> ValidationException : throws
    TaskService ..> ValidationException : throws
    SessionService ..> ValidationException : throws
    StudentService ..> ValidationException : throws
```

### Persistence flow

```mermaid
flowchart LR
    A["Service mutation<br/>(add / update / delete)"] --> B["Validate input<br/>and references"]
    B -->|invalid| X["throw ValidationException<br/>in-memory state unchanged"]
    B -->|valid| C["Modify in-memory List"]
    C --> D["FileManager.saveXxx(list)"]
    D --> E["Write rows to<br/>same-folder .tmp file<br/>UTF-8"]
    E --> F{"Atomic move<br/>succeeds?"}
    F -->|yes| G["CSV on disk updated"]
    F -->|no - transient lock| H["Retry up to 4 times"]
    H --> I{"Still failing?"}
    I -->|no| G
    I -->|yes| J["Fallback: non-atomic replace<br/>with retry"]
    J -->|success| G
    J -->|failure| K["Delete temp file<br/>rollback in-memory List<br/>throw DataAccessException"]
```

---

## 3. Swing UI Architecture

```mermaid
classDiagram
    direction TB

    class Main {
        +main(args)$
        -configureLookAndFeel()$
        -launchGui()$
        -runInitDemo()$
    }

    class DashboardFrame {
        -PlannerContext context
        -Map~String,AppPanel~ panels
        -Map~String,SidebarButton~ navButtons
        -String currentKey
        +navigateTo(key)
        +openFocusSession(subjectId, plannedMinutes)
        +openProfileDialog()
        +notifyDataChanged()
        +showSuccess(message)
        +showInfo(message)
        +showError(message)
        -toggleTheme()
        -showToast(message, kind)
        -rebuildUi(key)
    }

    class AppPanel {
        <<abstract>>
        #PlannerContext context
        #DashboardFrame frame
        +onShow()
        +refreshData()
    }

    class DashboardPanel
    class SubjectPanel
    class TaskPanel
    class SchedulerPanel
    class StudySessionPanel {
        -static boolean sessionActive
        -boolean active
        -javax.swing.Timer tickTimer
        +isSessionActive()$ boolean
        +prepareSession(subjectId, minutes)
        -startSession()
        -togglePause()
        -stopEarly()
        -finishSession(recordedSeconds)
    }
    class ProgressPanel

    class FormDialog {
        <<abstract>>
        #setForm(form)
        #addLeadingButton(component)
        #setError(message)
        #clearError()
        #closeSuccessfully()
        #onSave()*
    }

    class SubjectDialog
    class TaskDialog
    class ProfileDialog

    class UITheme {
        +setDark(dark)$
        +bg()$ Color
        +surface()$ Color
        +text()$ Color
        +primary()$ Color
        +font(style, size)$ Font
    }

    class UIHelper {
        +pageScroll(content)$
        +styleCombo(combo)$
        +styleSpinner(spinner)$
        +styleTable(table)$
        +fieldGroup(label, component)$
        +emptyState(title, message, glyph)$
    }

    class RoundedPanel
    class GradientPanel
    class ModernButton
    class RoundIconButton
    class Badge
    class RoundedTextField
    class ProgressBar
    class BarChartPanel
    class DonutChartPanel
    class IconFactory {
        +icon(glyph, size, color)$ Icon
    }
    class NotificationsPopup

    Main ..> DashboardFrame : launches
    DashboardFrame *-- DashboardPanel
    DashboardFrame *-- SubjectPanel
    DashboardFrame *-- TaskPanel
    DashboardFrame *-- SchedulerPanel
    DashboardFrame *-- StudySessionPanel
    DashboardFrame *-- ProgressPanel
    DashboardFrame *-- NotificationsPopup
    DashboardFrame ..> UITheme

    AppPanel <|-- DashboardPanel
    AppPanel <|-- SubjectPanel
    AppPanel <|-- TaskPanel
    AppPanel <|-- SchedulerPanel
    AppPanel <|-- StudySessionPanel
    AppPanel <|-- ProgressPanel

    FormDialog <|-- SubjectDialog
    FormDialog <|-- TaskDialog
    FormDialog <|-- ProfileDialog

    SubjectPanel ..> SubjectDialog : opens
    TaskPanel ..> TaskDialog : opens
    DashboardFrame ..> ProfileDialog : opens

    DashboardPanel --> ProgressService
    SchedulerPanel --> SchedulerService
    StudySessionPanel --> SessionService
    SubjectPanel --> SubjectService
    TaskPanel --> TaskService

    DashboardPanel ..> BarChartPanel
    DashboardPanel ..> DonutChartPanel
    ProgressPanel ..> BarChartPanel
    ProgressPanel ..> DonutChartPanel
    DashboardPanel ..> RoundedPanel
    SubjectPanel ..> RoundedPanel
    SchedulerPanel ..> RoundedPanel
    ProgressPanel ..> RoundedPanel
    UIHelper ..> UITheme
    RoundedPanel ..> UITheme
    BarChartPanel ..> UITheme
```

### Page navigation map

```mermaid
flowchart LR
    S["Sidebar"] --> D["Dashboard"]
    S --> SUB["Subjects"]
    S --> T["Tasks & Assignments"]
    S --> SCH["Smart Study Scheduler"]
    S --> SES["Study Session"]
    S --> PR["Progress"]

    D -->|"Plan my day"| SCH
    D -->|"Start focus"| SES
    D -->|"View all tasks"| T
    SCH -->|"Start Session on recommendation"| SES
    SUB -->|"Add / Edit Subject"| SD["SubjectDialog (modal)"]
    T -->|"Add / Edit Task"| TD["TaskDialog (modal)"]
    TOP["Profile card edit"] --> PD["ProfileDialog (modal)"]
    SES -.->|"timer keeps running<br/>panels stay cached"| D
```

---

## 4. Application Startup Workflow

```mermaid
flowchart TD
    A["main(args)"] --> B{"--help or -h?"}
    B -->|yes| H["Print usage and exit"]
    B -->|no| C{"--init-demo?"}
    C -->|yes| ID["Resolve data directory<br/>delete existing CSV data<br/>new PlannerContext<br/>resetDemoData()<br/>print counts and exit"]
    C -->|no| D["Configure system Look & Feel<br/>and tooltip timing"]
    D --> E["SwingUtilities.invokeLater(launchGui)"]
    E --> F["Resolve dataDir:<br/>-Dsmartstudyplanner.dataDir or ./data"]
    F --> G["new PlannerContext(dataDir)"]
    G --> I{"All four CSV files<br/>missing (fresh install)?"}
    I -->|yes| J["DemoDataService.seed()<br/>writes demo CSVs"]
    I -->|no| K["Load student, subjects, tasks, sessions<br/>from CSV files"]
    J --> L["new DashboardFrame(context)"]
    K --> L
    L --> M["Apply saved theme from student.csv"]
    M --> N["Build sidebar, top bar and six pages"]
    N --> O["Show Dashboard and refresh chrome"]
    G -->|"DataAccessException / ValidationException"| P["showStartupError dialog<br/>bad CSV is left untouched"]
```

---

## 5. Study Session Lifecycle (Sequence Diagram)

```mermaid
sequenceDiagram
    actor Student
    participant Frame as DashboardFrame
    participant Panel as StudySessionPanel
    participant Timer as javax.swing.Timer
    participant Service as SessionService
    participant Disk as sessions.csv

    Student->>Frame: Click "Start Focus" or "Start Session"
    Frame->>Panel: navigateTo("session") + prepareSession(subjectId, minutes)
    Panel-->>Student: Setup form prefilled; timer NOT started yet
    Student->>Panel: Click "Start Focus Session"
    Panel->>Panel: validate subject and duration (5–240 min)
    Panel->>Timer: start (ticks every second)
    Panel->>Panel: sessionActive = true; active = true
    loop Every second while running
        Timer->>Panel: onTick()
        Panel->>Panel: elapsedSeconds++, update TimerRing
    end
    alt Student navigates to another page
        Note over Panel,Timer: Panel stays cached and Timer keeps running.<br/>Theme toggle and profile edit show an info toast.
    end
    alt Student pauses / resumes
        Student->>Panel: Pause / Resume
        Panel->>Timer: stop() / start()
    end
    alt Countdown reaches zero
        Timer->>Panel: onTick() detects remaining <= 0
        Panel->>Service: add(StudySession with planned duration)
        Service->>Disk: saveSessions(...) (temp file + move)
        Panel->>Frame: notifyDataChanged(); showSuccess(...)
    else Student stops early
        Student->>Panel: Stop Early
        alt elapsed < 60 seconds
            Panel-->>Student: Confirm "discard session?"
            Student->>Panel: Yes
            Panel->>Panel: clearActive() (nothing saved)
            Panel->>Frame: showInfo("Session discarded...")
        else elapsed >= 60 seconds
            Panel-->>Student: Confirm "finish and save partial session?"
            Student->>Panel: Yes
            Panel->>Service: add(partial StudySession)
            Service->>Disk: saveSessions(...)
            Panel->>Frame: notifyDataChanged(); showSuccess(...)
        end
    end
```

---

## 6. Smart Scheduling Activity Flow

```mermaid
flowchart TD
    A["Open Dashboard or Scheduler"] --> B["Load subjects, open tasks, sessions, student"]
    B --> C["analyzeBalance(subjects, sessions, today)<br/>hours in last 7 days per subject"]
    C --> D["For each open task<br/>build score:"]
    D --> E["task priority base<br/>+ deadline urgency<br/>+ In Progress bonus<br/>+ subject priority<br/>+ balance boost (0..10)"]
    E --> F["suggestedMinutes = <br/>f(priority + urgency) capped by estimate,<br/>step 5, clamp 15–90"]
    F --> G["Sort recommendations by score desc,<br/>then deadline, priority, title, id"]
    G --> H["Display top recommendations + reasons"]
    H --> I{"Student clicks<br/>Start Session?"}
    I -->|yes| J["navigateTo(session) and prefill<br/>subject + suggested duration"]
    I -->|no| K["generateDailySchedule(from = now)"]
    K --> L["remaining = dailyGoal - today's logged time"]
    L --> M{"remaining minutes >= 15<br/>and recommendations remain?"}
    M -->|no| N["Return empty list<br/>show goal-met / all-caught-up state"]
    M -->|yes| O["cursor = next quarter-hour after now"]
    O --> P["Take next ranked recommendation<br/>block = min(suggested, remaining, until midnight)"]
    P --> Q{"block >= 15 minutes?"}
    Q -->|no| R["Stop; skip block"]
    Q -->|yes| S["Add ScheduledBlock,<br/>advance cursor, reduce remaining,<br/>mark task used"]
    S --> M
    R --> T["Show Today's Plan blocks"]
```

---

## 7. Task Status State Transition

```mermaid
stateDiagram-v2
    [*] --> PENDING: add task (status Pending)
    PENDING --> IN_PROGRESS: edit status
    IN_PROGRESS --> PENDING: edit status
    PENDING --> COMPLETED: mark complete\n(completedAt set)
    IN_PROGRESS --> COMPLETED: mark complete\n(completedAt set)
    COMPLETED --> PENDING: reopened\n(completedAt cleared)
    COMPLETED --> IN_PROGRESS: reopened\n(completedAt cleared)
    PENDING --> [*]: delete task
    IN_PROGRESS --> [*]: delete task
    COMPLETED --> [*]: delete task
```

`completedAt` is managed by `TaskService`: it is automatically set when a task becomes `COMPLETED` and cleared when a completed task is reopened, so status and completion time can never disagree.
