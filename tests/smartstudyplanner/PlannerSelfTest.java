package smartstudyplanner;

import smartstudyplanner.model.AppNotification;
import smartstudyplanner.model.BalanceInsight;
import smartstudyplanner.model.Priority;
import smartstudyplanner.model.ProductivityScore;
import smartstudyplanner.model.Recommendation;
import smartstudyplanner.model.ScheduledBlock;
import smartstudyplanner.model.Student;
import smartstudyplanner.model.StudySession;
import smartstudyplanner.model.StudyTask;
import smartstudyplanner.model.Subject;
import smartstudyplanner.model.SubjectProgress;
import smartstudyplanner.model.TaskStatus;
import smartstudyplanner.model.ThemeMode;
import smartstudyplanner.service.PlannerContext;
import smartstudyplanner.service.ProgressService;
import smartstudyplanner.service.SchedulerService;
import smartstudyplanner.service.SessionService;
import smartstudyplanner.service.StudentService;
import smartstudyplanner.service.SubjectService;
import smartstudyplanner.service.TaskService;
import smartstudyplanner.util.CsvUtil;
import smartstudyplanner.util.DataAccessException;
import smartstudyplanner.util.DateTimeUtil;
import smartstudyplanner.util.FileManager;
import smartstudyplanner.util.IdGenerator;
import smartstudyplanner.util.NotificationManager;
import smartstudyplanner.util.ValidationException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Dependency-free test runner. Run with: java -cp "out;out-test" smartstudyplanner.PlannerSelfTest
 */
public final class PlannerSelfTest {
    private static int passed = 0;
    private static int failed = 0;
    private static final List<String> failures = new ArrayList<>();

    private interface TestBody {
        void run() throws Exception;
    }

    public static void main(String[] args) {
        run("enums, dates and formatting", PlannerSelfTest::testEnumsAndDates);
        run("model validation and status rules", PlannerSelfTest::testModelValidation);
        run("CSV quoting and malformed input", PlannerSelfTest::testCsv);
        run("fresh install seeds and reloads demo data", PlannerSelfTest::testDemoSeed);
        run("CRUD validation, completion state and persistence", PlannerSelfTest::testCrudAndPersistence);
        run("rollback when persistence fails", PlannerSelfTest::testRollback);
        run("cascade subject delete and demo reset", PlannerSelfTest::testCascadeAndReset);
        run("scheduler scoring, ranking and suggestions", PlannerSelfTest::testSchedulerScoring);
        run("scheduler balance analysis", PlannerSelfTest::testSchedulerBalance);
        run("daily schedule generation and bounds", PlannerSelfTest::testScheduleGeneration);
        run("progress analytics and productivity score", PlannerSelfTest::testProgress);
        run("notifications for deadlines, goal and schedule", PlannerSelfTest::testNotifications);
        run("corrupt data files are reported, not overwritten", PlannerSelfTest::testCorruptFiles);

        System.out.println();
        System.out.println("Tests run: " + (passed + failed) + ", Passed: " + passed + ", Failed: " + failed);
        if (failed > 0) {
            for (String failure : failures) {
                System.err.println("FAILED: " + failure);
            }
            System.exit(1);
        }
    }

    private static void run(String name, TestBody body) {
        try {
            body.run();
            passed++;
            System.out.println("[PASS] " + name);
        } catch (Throwable t) {
            failed++;
            failures.add(name + " -> " + t);
            System.out.println("[FAIL] " + name + " -> " + t);
        }
    }

    // ------------------------------------------------------------------ tests

    private static void testEnumsAndDates() throws Exception {
        equal(Priority.HIGH, Priority.fromString("high"), "priority case-insensitive parse");
        equal(3, Priority.HIGH.getWeight(), "high weight");
        equal(Priority.LOW, Priority.fromString("Low"), "priority label parse");
        expect(IllegalArgumentException.class, () -> Priority.fromString("urgent"), "bad priority");
        equal(TaskStatus.IN_PROGRESS, TaskStatus.fromString("In Progress"), "status label parse");
        equal(TaskStatus.COMPLETED, TaskStatus.fromString("completed"), "status name parse");
        expect(IllegalArgumentException.class, () -> TaskStatus.fromString("done"), "bad status");
        equal(ThemeMode.DARK, ThemeMode.fromString("dark"), "theme parse");
        equal(ThemeMode.LIGHT, ThemeMode.fromString("anything"), "theme fallback");

        equal(LocalDate.of(2026, 12, 25), DateTimeUtil.parseInputDate("25-12-2026"), "valid date");
        expect(ValidationException.class, () -> DateTimeUtil.parseInputDate("31-02-2026"), "invalid calendar date");
        expect(ValidationException.class, () -> DateTimeUtil.parseInputDate("2026-12-25"), "wrong date format");
        expect(ValidationException.class, () -> DateTimeUtil.parseInputDate("  "), "empty date");
        equal("25-12-2026", DateTimeUtil.formatInputDate(LocalDate.of(2026, 12, 25)), "input format");
        equal("1h 30m", DateTimeUtil.formatMinutes(90), "minutes format");
        equal("2h", DateTimeUtil.formatMinutes(120), "whole hours format");
        equal("45m", DateTimeUtil.formatMinutes(45), "minutes only format");
        equal("60:00", DateTimeUtil.formatClock(3600), "clock format");
        equal("04:05", DateTimeUtil.formatClock(245), "clock format padded");
        equal("2.5 h", DateTimeUtil.formatHours(2.5), "hours format");
        equal(LocalDate.of(2026, 12, 14), DateTimeUtil.startOfWeek(LocalDate.of(2026, 12, 16)), "week start");
        equal("Good morning", DateTimeUtil.greeting(LocalDateTime.of(2026, 12, 15, 8, 0)), "morning greeting");
        equal("Good afternoon", DateTimeUtil.greeting(LocalDateTime.of(2026, 12, 15, 14, 0)), "afternoon greeting");
        equal("Good evening", DateTimeUtil.greeting(LocalDateTime.of(2026, 12, 15, 20, 0)), "evening greeting");
        check(IdGenerator.nextId("SUB").matches("SUB-[0-9A-F]{8}"), "id format");
        check(!IdGenerator.nextId("SUB").equals(IdGenerator.nextId("SUB")), "ids differ");
    }

    private static void testModelValidation() throws Exception {
        expect(ValidationException.class, () -> new Subject("S1", " ", "", Priority.HIGH, 3, "#6366F1"),
                "empty subject name");
        expect(ValidationException.class, () -> new Subject("S1", "Math", "", Priority.HIGH, 0.2, "#6366F1"),
                "weekly hours too low");
        expect(ValidationException.class, () -> new Subject("S1", "Math", "", Priority.HIGH, 61, "#6366F1"),
                "weekly hours too high");
        expect(ValidationException.class, () -> new Subject("S1", "Math", "", Priority.HIGH, 3, "blue"),
                "bad color");
        Subject subject = new Subject("S1", "  Math  ", "  Algebra  ", Priority.HIGH, 3.5, "#6366F1");
        equal("Math", subject.getName(), "name trimmed");
        equal("Algebra", subject.getDescription(), "description trimmed");
        equal(3, subject.getPriorityWeight(), "priority weight via interface");

        LocalDate today = LocalDate.of(2026, 12, 15);
        expect(ValidationException.class, () -> new StudyTask("T1", "S1", "ab", "", Priority.HIGH, today,
                TaskStatus.PENDING, 60), "title too short");
        expect(ValidationException.class, () -> new StudyTask("T1", "S1", "Valid title", "", Priority.HIGH, today,
                TaskStatus.PENDING, 10), "estimate too low");
        expect(ValidationException.class, () -> new StudyTask("T1", "S1", "Valid title", "", Priority.HIGH, today,
                TaskStatus.PENDING, 500), "estimate too high");
        expect(ValidationException.class, () -> new StudyTask("T1", "S1", "Valid title", "", Priority.HIGH, null,
                TaskStatus.PENDING, 60), "null deadline");

        StudyTask task = new StudyTask("T1", "S1", "Valid title", "", Priority.HIGH, today,
                TaskStatus.PENDING, 60);
        check(!task.isOverdue(today), "pending due today is not overdue");
        check(task.isDueToday(today), "due today flag");
        check(task.isDueWithin(today, 3), "due within window");
        task.changeStatus(TaskStatus.COMPLETED, LocalDateTime.of(2026, 12, 14, 10, 0));
        check(task.getCompletedAt() != null, "completedAt recorded");
        equal(LocalDateTime.of(2026, 12, 14, 10, 0), task.getCompletedAt(), "completedAt exact");
        task.changeStatus(TaskStatus.COMPLETED, LocalDateTime.of(2026, 12, 15, 11, 0));
        equal(LocalDateTime.of(2026, 12, 14, 10, 0), task.getCompletedAt(), "completedAt preserved");
        task.changeStatus(TaskStatus.PENDING, LocalDateTime.of(2026, 12, 15, 11, 0));
        check(task.getCompletedAt() == null, "completedAt cleared on reopen");
        StudyTask overdue = new StudyTask("T2", "S1", "Late work", "", Priority.LOW, today.minusDays(2),
                TaskStatus.PENDING, 30);
        check(overdue.isOverdue(today), "overdue detected");
        equal(-2L, overdue.getDaysUntil(today), "days until negative");
        check(!overdue.isDueWithin(today, 3), "overdue is not upcoming");
        StudyTask doneOverdue = new StudyTask("T3", "S1", "Done late", "", Priority.LOW, today.minusDays(2),
                TaskStatus.COMPLETED, 30, LocalDateTime.of(2026, 12, 14, 9, 0), LocalDateTime.now());
        check(!doneOverdue.isOverdue(today), "completed task never overdue");

        expect(ValidationException.class, () -> new StudySession("X", "S1", today.atTime(10, 0),
                today.atTime(9, 0), 30, 1800, LocalDateTime.now()), "session end before start");
        expect(ValidationException.class, () -> new StudySession("X", "S1", today.atTime(10, 0),
                today.atTime(10, 30), 0, 1800, LocalDateTime.now()), "planned minutes invalid");
        expect(ValidationException.class, () -> new StudySession("X", "S1", today.atTime(10, 0),
                today.atTime(10, 30), 30, 0, LocalDateTime.now()), "duration invalid");
        StudySession session = new StudySession("X", "S1", today.atTime(10, 0), today.atTime(10, 30), 30,
                1800, LocalDateTime.now());
        near(0.5, session.getHours(), 0.0001, "session hours");
        near(30.0, session.getDurationMinutes(), 0.0001, "session minutes");

        expect(ValidationException.class, () -> new Student("STU", "A", 2.0, ThemeMode.LIGHT), "name too short");
        expect(ValidationException.class, () -> new Student("STU", "Alex", 0.2, ThemeMode.LIGHT), "goal too low");
        expect(ValidationException.class, () -> new Student("STU", "Alex", 17, ThemeMode.LIGHT), "goal too high");
        Student student = new Student("STU", "Alex Morgan", 2.5, ThemeMode.DARK);
        equal("AM", student.getInitials(), "initials");
        equal(150, student.getDailyGoalMinutes(), "goal minutes");
        equal("Alex Morgan", student.copy().getName(), "student copy");
    }

    private static void testCsv() throws Exception {
        List<String> row = List.of("a,b", "say \"hi\"", "line1\nline2", " padded ", "");
        String encoded = CsvUtil.encodeRow(row);
        check(encoded.contains("\"a,b\""), "comma field quoted");
        check(encoded.contains("\"say \"\"hi\"\"\""), "quotes doubled");
        List<List<String>> parsed = CsvUtil.parse("h1,h2,h3,h4,h5\r\n" + encoded + "\r\n");
        equal(2, parsed.size(), "two records parsed");
        equal(row, parsed.get(1), "embedded commas quotes and newline survive");
        List<List<String>> blankLines = CsvUtil.parse("h1,h2\n\na,b\n\n");
        equal(2, blankLines.size(), "blank lines ignored");
        expect(DataAccessException.class, () -> CsvUtil.parse("h1,h2\n\"unterminated,value"), "unterminated quote");
    }

    private static void testDemoSeed() throws Exception {
        Path dir = Files.createTempDirectory("ssp-demo-");
        try {
            PlannerContext ctx = new PlannerContext(dir.resolve("data"));
            equal(5, ctx.getSubjectService().getAll().size(), "demo subjects");
            equal(13, ctx.getTaskService().getAll().size(), "demo tasks");
            int sessions = ctx.getSessionService().getAll().size();
            check(sessions == 12 || sessions == 13, "demo sessions 12 or 13, got " + sessions);
            equal("Student", ctx.getStudentService().getStudent().getName(), "default student name");
            near(2.0, ctx.getStudentService().getStudent().getDailyGoalHours(), 0.0001, "default goal");
            for (String file : List.of("student.csv", "subjects.csv", "tasks.csv", "sessions.csv")) {
                check(Files.exists(dir.resolve("data").resolve(file)), file + " created");
            }
            Map<TaskStatus, Integer> counts = new ProgressService().getStatusCounts(ctx.getTaskService().getAll());
            equal(3, counts.get(TaskStatus.COMPLETED), "demo completed tasks");
            equal(2, counts.get(TaskStatus.IN_PROGRESS), "demo in-progress tasks");
            equal(8, counts.get(TaskStatus.PENDING), "demo pending tasks");

            PlannerContext reopened = new PlannerContext(dir.resolve("data"));
            equal(5, reopened.getSubjectService().getAll().size(), "reopen does not duplicate subjects");
            equal(13, reopened.getTaskService().getAll().size(), "reopen does not duplicate tasks");
            equal(sessions, reopened.getSessionService().getAll().size(), "reopen keeps sessions");
        } finally {
            deleteRecursively(dir);
        }
    }

    private static void testCrudAndPersistence() throws Exception {
        Path dir = Files.createTempDirectory("ssp-crud-");
        try {
            FileManager fm = new FileManager(dir);
            SubjectService subjects = new SubjectService(fm);
            TaskService tasks = new TaskService(fm, subjects);
            SessionService sessions = new SessionService(fm, subjects);
            StudentService student = new StudentService(fm);

            Subject algorithms = subjects.add(new Subject("SUB-A", "Algorithms", "Sorting, graphs", Priority.HIGH,
                    4.0, "#6366F1"));
            subjects.add(new Subject("SUB-B", "Writing", "Essays", Priority.LOW, 1.0, "#10B981"));
            equal(2, subjects.getAll().size(), "two subjects stored");
            expect(ValidationException.class, () -> subjects.add(new Subject("SUB-C", " algorithms ",
                    "", Priority.LOW, 1, "#10B981")), "duplicate name case-insensitive");
            expect(ValidationException.class, () -> subjects.add(new Subject("SUB-A", "Different",
                    "", Priority.LOW, 1, "#10B981")), "duplicate id");
            expect(ValidationException.class, () -> tasks.add(new StudyTask("TSK-X", "SUB-MISSING",
                    "Orphan task", "", Priority.HIGH, LocalDate.now(), TaskStatus.PENDING, 30)),
                    "task requires existing subject");

            LocalDate today = LocalDate.of(2026, 12, 15);
            tasks.add(new StudyTask("TSK-A", "SUB-A", "Dijkstra exercise", "Use a priority queue",
                    Priority.HIGH, today, TaskStatus.PENDING, 60));
            tasks.add(new StudyTask("TSK-B", "SUB-A", "Already finished", "Done earlier",
                    Priority.MEDIUM, today.plusDays(2), TaskStatus.COMPLETED, 45));
            StudyTask storedCompleted = tasks.findById("TSK-B").orElseThrow();
            check(storedCompleted.getCompletedAt() != null, "completion timestamp auto-recorded");
            tasks.add(new StudyTask("TSK-Y", "SUB-A", "Second open task", "With a duplicate id check below",
                    Priority.HIGH, today, TaskStatus.PENDING, 30));
            expect(ValidationException.class, () -> tasks.add(new StudyTask("TSK-Y", "SUB-A",
                    "Duplicate id task", "", Priority.HIGH, today, TaskStatus.PENDING, 30)), "duplicate task id");
            expect(ValidationException.class, () -> tasks.update(new StudyTask("TSK-MISSING", "SUB-A",
                    "Missing task", "", Priority.HIGH, today, TaskStatus.PENDING, 30)), "update missing task");

            LocalDateTime completion = LocalDateTime.of(2026, 12, 14, 20, 0);
            StudyTask reopen = tasks.findById("TSK-A").orElseThrow();
            reopen.changeStatus(TaskStatus.COMPLETED, completion);
            tasks.update(reopen);
            equal(completion, tasks.findById("TSK-A").orElseThrow().getCompletedAt(), "explicit completion kept");
            StudyTask reopenAgain = tasks.findById("TSK-A").orElseThrow();
            reopenAgain.changeStatus(TaskStatus.IN_PROGRESS, LocalDateTime.now());
            tasks.update(reopenAgain);
            check(tasks.findById("TSK-A").orElseThrow().getCompletedAt() == null, "reopen clears timestamp");
            StudyTask reopenCompleted = tasks.findById("TSK-A").orElseThrow();
            reopenCompleted.changeStatus(TaskStatus.COMPLETED, LocalDateTime.of(2026, 12, 15, 9, 0));
            tasks.update(reopenCompleted);
            equal(LocalDateTime.of(2026, 12, 15, 9, 0), tasks.findById("TSK-A").orElseThrow().getCompletedAt(),
                    "re-completion gets new timestamp");

            expect(ValidationException.class, () -> sessions.add(new StudySession("SES-X", "SUB-MISSING",
                    today.atTime(9, 0), today.atTime(9, 30), 30, 1800, LocalDateTime.now())),
                    "session requires subject");
            sessions.add(new StudySession("SES-A", "SUB-A", today.atTime(9, 0), today.atTime(9, 30), 30,
                    1800, LocalDateTime.now()));
            equal(1, sessions.getAll().size(), "session recorded");

            Subject updated = algorithms.copy();
            updated.setName("Advanced Algorithms");
            updated.setWeeklyStudyHours(5.5);
            updated.setPriority(Priority.MEDIUM);
            subjects.update(updated);
            equal("Advanced Algorithms", subjects.findById("SUB-A").orElseThrow().getName(), "subject updated");
            near(5.5, subjects.findById("SUB-A").orElseThrow().getWeeklyStudyHours(), 0.0001, "hours updated");

            Student profile = student.updateProfile("Alex Morgan", 3.0);
            equal("Alex Morgan", profile.getName(), "profile updated");
            student.updateTheme(ThemeMode.DARK);

            // Reload from disk with brand-new service instances.
            SubjectService subjects2 = new SubjectService(fm);
            TaskService tasks2 = new TaskService(fm, subjects2);
            SessionService sessions2 = new SessionService(fm, subjects2);
            StudentService student2 = new StudentService(fm);
            equal(2, subjects2.getAll().size(), "subjects persisted");
            equal("Advanced Algorithms", subjects2.findById("SUB-A").orElseThrow().getName(), "subject update persisted");
            equal(3, tasks2.getAll().size(), "tasks persisted");
            equal(TaskStatus.COMPLETED, tasks2.findById("TSK-A").orElseThrow().getStatus(), "status persisted");
            equal(LocalDateTime.of(2026, 12, 15, 9, 0), tasks2.findById("TSK-A").orElseThrow().getCompletedAt(),
                    "completedAt persisted");
            check(tasks2.findById("TSK-B").orElseThrow().getCompletedAt() != null, "auto timestamp persisted");
            equal(1, sessions2.getAll().size(), "session persisted");
            near(0.5, sessions2.getAll().get(0).getHours(), 0.0001, "session hours persisted");
            equal("Alex Morgan", student2.getStudent().getName(), "profile persisted");
            near(3.0, student2.getStudent().getDailyGoalHours(), 0.0001, "goal persisted");
            equal(ThemeMode.DARK, student2.getStudent().getTheme(), "theme persisted");

            tasks2.delete("TSK-B");
            equal(2, tasks2.getAll().size(), "task deleted");
            expect(ValidationException.class, () -> tasks2.delete("TSK-B"), "deleting a missing task is rejected");
            equal(2, new TaskService(fm, new SubjectService(fm)).getAll().size(), "deletion persisted");

            sessions2.delete("SES-A");
            equal(0, sessions2.getAll().size(), "session deleted");
            expect(ValidationException.class, () -> sessions2.delete("SES-A"), "deleting missing session rejected");
            expect(ValidationException.class, () -> sessions2.delete("SES-A"), "missing session delete still rejected");
        } finally {
            deleteRecursively(dir);
        }
        verifyMissingDeleteIsRejected();
    }

    private static void verifyMissingDeleteIsRejected() throws Exception {
        Path dir = Files.createTempDirectory("ssp-delete-");
        try {
            FileManager fm = new FileManager(dir);
            SubjectService subjects = new SubjectService(fm);
            TaskService tasks = new TaskService(fm, subjects);
            subjects.add(new Subject("SUB-A", "Algorithms", "", Priority.HIGH, 4.0, "#6366F1"));
            tasks.add(new StudyTask("TSK-A", "SUB-A", "Task one", "", Priority.HIGH, LocalDate.now(),
                    TaskStatus.PENDING, 30));
            tasks.delete("TSK-A");
            expect(ValidationException.class, () -> tasks.delete("TSK-A"), "delete missing task");
            expect(ValidationException.class, () -> tasks.delete("TSK-A"), "delete missing task again");
            equal(0, tasks.getAll().size(), "store still empty");
        } finally {
            deleteRecursively(dir);
        }
    }

    private static void testRollback() throws Exception {
        Path dir = Files.createTempDirectory("ssp-rollback-");
        try {
            FileManager failing = new FileManager(dir) {
                @Override
                public void saveSubjects(List<Subject> subjects) throws DataAccessException {
                    throw new DataAccessException("Simulated disk failure");
                }
            };
            SubjectService subjects = new SubjectService(failing);
            Subject first = new Subject("SUB-1", "Physics", "", Priority.HIGH, 4.0, "#6366F1");
            expect(DataAccessException.class, () -> subjects.add(first), "add failure propagated");
            equal(0, subjects.getAll().size(), "add rolled back");

            FileManager fm = new FileManager(dir);
            SubjectService seeded = new SubjectService(fm);
            seeded.add(new Subject("SUB-1", "Physics", "", Priority.HIGH, 4.0, "#6366F1"));
            FileManager failingManager = new FileManager(dir) {
                @Override
                public void saveSubjects(List<Subject> subjects) throws DataAccessException {
                    throw new DataAccessException("Simulated disk failure");
                }
            };
            SubjectService failingSubjects = new SubjectService(failingManager);
            Subject edited = failingSubjects.findById("SUB-1").orElseThrow();
            edited.setName("Changed Physics");
            expect(DataAccessException.class, () -> failingSubjects.update(edited), "update failure propagated");
            equal("Physics", failingSubjects.findById("SUB-1").orElseThrow().getName(), "update rolled back");
            expect(DataAccessException.class, () -> failingSubjects.delete("SUB-1"), "delete failure propagated");
            equal(1, failingSubjects.getAll().size(), "delete rolled back");
        } finally {
            deleteRecursively(dir);
        }
    }

    private static void testCascadeAndReset() throws Exception {
        Path dir = Files.createTempDirectory("ssp-cascade-");
        try {
            PlannerContext ctx = new PlannerContext(dir.resolve("data"));
            int dataTasksBefore = ctx.getTaskService().getAll().size();
            int dataSessionsBefore = ctx.getSessionService().getAll().size();
            long dsTasks = ctx.getTaskService().getBySubject("SUB-001").size();
            long dsSessions = ctx.getSessionService().getAll().stream()
                    .filter(s -> s.getSubjectId().equals("SUB-001")).count();
            check(dsTasks > 0 && dsSessions > 0, "demo subject has dependent records");

            ctx.deleteSubjectCascade("SUB-001");
            check(ctx.getSubjectService().findById("SUB-001").isEmpty(), "cascaded subject removed");
            equal(0, ctx.getTaskService().getBySubject("SUB-001").size(), "cascaded tasks removed");
            equal(0L, ctx.getSessionService().getAll().stream()
                    .filter(s -> s.getSubjectId().equals("SUB-001")).count(), "cascaded sessions removed");
            equal(dataTasksBefore - (int) dsTasks, ctx.getTaskService().getAll().size(), "other tasks remain");
            equal(dataSessionsBefore - (int) dsSessions, ctx.getSessionService().getAll().size(),
                    "other sessions remain");
            expect(ValidationException.class, () -> ctx.deleteSubjectCascade("SUB-001"), "missing cascade rejected");

            ctx.getStudentService().updateProfile("Jamie", 1.0);
            ctx.resetDemoData();
            equal(5, ctx.getSubjectService().getAll().size(), "reset restores demo subjects");
            equal(13, ctx.getTaskService().getAll().size(), "reset restores demo tasks");
            equal("Student", ctx.getStudentService().getStudent().getName(), "reset restores profile");

            PlannerContext reopened = new PlannerContext(dir.resolve("data"));
            equal(5, reopened.getSubjectService().getAll().size(), "reset persisted");
        } finally {
            deleteRecursively(dir);
        }
    }

    private static Subject subject(String id, Priority priority, double weeklyHours) throws Exception {
        return new Subject(id, "Subject " + id, "", priority, weeklyHours, "#6366F1");
    }

    private static void testSchedulerScoring() throws Exception {
        LocalDate today = LocalDate.of(2026, 12, 15);
        SchedulerService scheduler = new SchedulerService();
        List<Subject> subjects = List.of(subject("S1", Priority.HIGH, 5.0), subject("S2", Priority.LOW, 5.0));
        List<StudyTask> tasks = List.of(
                new StudyTask("T1", "S1", "Overdue high", "", Priority.HIGH, today.minusDays(2),
                        TaskStatus.PENDING, 60),
                new StudyTask("T2", "S2", "Today low", "", Priority.LOW, today, TaskStatus.PENDING, 60),
                new StudyTask("T3", "S1", "Soon medium", "", Priority.MEDIUM, today.plusDays(2),
                        TaskStatus.PENDING, 60),
                new StudyTask("T4", "S1", "Finished high", "", Priority.HIGH, today.minusDays(10),
                        TaskStatus.COMPLETED, 60, today.minusDays(9).atTime(10, 0), LocalDateTime.now()),
                new StudyTask("T5", "S2", "Far low", "", Priority.LOW, today.plusDays(20),
                        TaskStatus.PENDING, 60));
        List<Recommendation> recs = scheduler.getRecommendations(subjects, tasks, List.of(), today);
        equal(4, recs.size(), "completed task excluded");
        equal("T1", recs.get(0).getTask().getId(), "overdue first");
        near(112.0, recs.get(0).getScore(), 0.001, "overdue score");
        equal("T3", recs.get(1).getTask().getId(), "soon medium second");
        near(71.0, recs.get(1).getScore(), 0.001, "soon medium score");
        equal("T2", recs.get(2).getTask().getId(), "today low third");
        near(67.0, recs.get(2).getScore(), 0.001, "today low score");
        equal("T5", recs.get(3).getTask().getId(), "far low last");
        near(14 + 4 + 3 + 10, recs.get(3).getScore(), 0.001, "far low score");
        check(recs.get(0).getExplanations().size() >= 4, "multiple explanations present");
        check(recs.get(0).getExplanations().stream().anyMatch(e -> e.contains("Overdue by 2 days")),
                "overdue explanation");
        check(recs.get(0).getPrimaryReason().contains("High priority"), "primary reason");

        equal("T1", scheduler.recommendNext(subjects, tasks, List.of(), today).orElseThrow().getTask().getId(),
                "recommendNext top");
        equal(60, scheduler.suggestedMinutes(tasks.get(0), today), "overdue high suggestion capped by estimate");
        equal(50, scheduler.suggestedMinutes(tasks.get(2), today), "medium 2-day suggestion");
        equal(45, scheduler.suggestedMinutes(tasks.get(1), today), "today low suggestion");
        equal(30, scheduler.suggestedMinutes(tasks.get(4), today), "far low suggestion capped by estimate");
        StudyTask bigLow = new StudyTask("BIG", "S1", "Big low task", "", Priority.LOW, today.plusDays(30),
                TaskStatus.PENDING, 480);
        equal(30, scheduler.suggestedMinutes(bigLow, today), "far low base duration");
        StudyTask tinyHigh = new StudyTask("TINY", "S1", "Tiny high task", "", Priority.HIGH, today,
                TaskStatus.PENDING, 15);
        equal(15, scheduler.suggestedMinutes(tinyHigh, today), "small estimate respected");
        StudyTask weird = new StudyTask("WEIRD", "S1", "Odd estimate", "", Priority.MEDIUM, today.plusDays(1),
                TaskStatus.PENDING, 17);
        equal(15, scheduler.suggestedMinutes(weird, today), "suggestion rounded to five");

        // In-progress bonus (+8) should lift an otherwise equal task above a pending one.
        List<StudyTask> pair = List.of(
                new StudyTask("P1", "S1", "Alpha pending", "", Priority.MEDIUM, today.plusDays(4),
                        TaskStatus.PENDING, 60),
                new StudyTask("P2", "S1", "Beta active", "", Priority.MEDIUM, today.plusDays(4),
                        TaskStatus.IN_PROGRESS, 60));
        List<Recommendation> pairRecs = scheduler.getRecommendations(subjects, pair, List.of(), today);
        equal("P2", pairRecs.get(0).getTask().getId(), "in-progress bonus ranks first");
        near(8.0, pairRecs.get(0).getScore() - pairRecs.get(1).getScore(), 0.001, "in-progress delta");

        // Title tie-break when all scoring factors are equal.
        List<StudyTask> named = List.of(
                new StudyTask("Z", "S1", "Zeta task", "", Priority.MEDIUM, today.plusDays(4),
                        TaskStatus.PENDING, 60),
                new StudyTask("A", "S1", "Alpha task", "", Priority.MEDIUM, today.plusDays(4),
                        TaskStatus.PENDING, 60));
        List<Recommendation> tie = scheduler.getRecommendations(subjects, named, List.of(), today);
        equal("Alpha task", tie.get(0).getTask().getTitle(), "title tie-break");

        // Orphan task is ignored instead of crashing.
        List<StudyTask> orphan = List.of(new StudyTask("ORPH", "NOPE", "Orphan task", "", Priority.HIGH,
                today, TaskStatus.PENDING, 30));
        equal(0, scheduler.getRecommendations(subjects, orphan, List.of(), today).size(), "orphan ignored");
        equal(0, scheduler.getRecommendations(subjects, List.of(), List.of(), today).size(), "no tasks");
        check(scheduler.recommendNext(subjects, List.of(), List.of(), today).isEmpty(), "empty recommendation");
    }

    private static StudySession sessionOn(String id, String subjectId, LocalDate day, int minutes) throws Exception {
        LocalDateTime start = day.atTime(18, 0);
        return new StudySession(id, subjectId, start, start.plusMinutes(minutes), minutes, minutes * 60,
                start.plusMinutes(minutes));
    }

    private static void testSchedulerBalance() throws Exception {
        LocalDate today = LocalDate.of(2026, 12, 15);
        SchedulerService scheduler = new SchedulerService();
        Subject a = subject("A", Priority.HIGH, 10.0);
        Subject b = subject("B", Priority.HIGH, 10.0);
        Subject c = subject("C", Priority.HIGH, 1.0);
        List<StudySession> sessions = List.of(
                sessionOn("S1", "B", today, 600),          // 10h for B today -> ratio 1.0
                sessionOn("S2", "C", today, 120),          // 2h for C -> ratio 2.0 (over)
                sessionOn("S3", "A", today.minusDays(7), 300)); // 7 days ago: outside rolling window

        List<BalanceInsight> insights = scheduler.analyzeBalance(List.of(a, b, c), sessions, today);
        equal("A", insights.get(0).getSubject().getId(), "least-covered first");
        equal(BalanceInsight.Status.UNDER_STUDIED, insights.get(0).getStatus(), "A under-studied");
        near(0.0, insights.get(0).getActualHours(), 0.001, "old session excluded");
        near(10.0, insights.get(0).getShortfallHours(), 0.001, "shortfall hours");
        check(insights.get(0).isUnderStudied(), "under-studied flag");
        equal("B", insights.get(1).getSubject().getId(), "B balanced");
        equal(BalanceInsight.Status.BALANCED, insights.get(1).getStatus(), "ratio 1.0 balanced");
        near(10.0, insights.get(1).getActualHours(), 0.001, "B actual");
        equal("C", insights.get(2).getSubject().getId(), "C over target");
        equal(BalanceInsight.Status.OVER_STUDIED, insights.get(2).getStatus(), "ratio 2 over");

        List<StudyTask> tasks = List.of(
                new StudyTask("TA", "A", "Task for A", "", Priority.HIGH, today, TaskStatus.PENDING, 60),
                new StudyTask("TB", "B", "Task for B", "", Priority.HIGH, today, TaskStatus.PENDING, 60));
        List<Recommendation> recs = scheduler.getRecommendations(List.of(a, b), tasks, sessions, today);
        equal("TA", recs.get(0).getTask().getId(), "under-studied subject gets boost");
        near(10.0, recs.get(0).getScore() - recs.get(1).getScore(), 0.001, "balance boost delta");
        check(recs.get(0).getExplanations().stream().anyMatch(e -> e.contains("balance boost")),
                "balance explanation present");
        check(recs.get(1).getExplanations().stream().noneMatch(e -> e.contains("balance boost")),
                "no boost for balanced subject");
    }

    private static void testScheduleGeneration() throws Exception {
        SchedulerService scheduler = new SchedulerService();
        LocalDate today = LocalDate.of(2026, 12, 15);
        LocalDateTime from = LocalDateTime.of(2026, 12, 15, 10, 7, 30);
        Student student = new Student("STU", "Alex", 2.0, ThemeMode.LIGHT);
        List<Subject> subjects = List.of(subject("S1", Priority.HIGH, 5.0));
        List<StudyTask> tasks = List.of(
                new StudyTask("T1", "S1", "High today", "", Priority.HIGH, today, TaskStatus.PENDING, 90),
                new StudyTask("T2", "S1", "Medium today", "", Priority.MEDIUM, today, TaskStatus.PENDING, 90),
                new StudyTask("T3", "S1", "Low today", "", Priority.LOW, today, TaskStatus.PENDING, 90));

        List<ScheduledBlock> blocks = scheduler.generateDailySchedule(subjects, tasks, List.of(), student, from);
        equal(2, blocks.size(), "goal 120m filled with two blocks");
        equal(LocalDateTime.of(2026, 12, 15, 10, 15), blocks.get(0).getStart(), "start rounded to quarter");
        equal(65, blocks.get(0).getDurationMinutes(), "first block 65 minutes");
        equal(LocalDateTime.of(2026, 12, 15, 11, 20), blocks.get(0).getEnd(), "first block end");
        equal(55, blocks.get(1).getDurationMinutes(), "second block trimmed to remaining goal");
        equal(LocalDateTime.of(2026, 12, 15, 12, 15), blocks.get(1).getEnd(), "second block end");
        equal("T2", blocks.get(1).getTask().getId(), "second-ranked task fills remaining goal");
        check(!blocks.get(0).getReason().isEmpty(), "block reason populated");

        equal(LocalDateTime.of(2026, 12, 15, 10, 15),
                scheduler.ceilToQuarterHour(LocalDateTime.of(2026, 12, 15, 10, 15)), "exact quarter unchanged");
        equal(LocalDateTime.of(2026, 12, 15, 10, 30),
                scheduler.ceilToQuarterHour(LocalDateTime.of(2026, 12, 15, 10, 15, 1)), "seconds push to next quarter");
        equal(LocalDateTime.of(2026, 12, 15, 10, 30),
                scheduler.ceilToQuarterHour(LocalDateTime.of(2026, 12, 15, 10, 29, 59)), "10:29 rounds up");

        // Goal already met -> no blocks.
        List<StudySession> met = List.of(sessionOn("S", "S1", today, 120));
        equal(0, scheduler.generateDailySchedule(subjects, tasks, met, student, from).size(), "goal met no blocks");

        // 20 minutes already studied -> 100 minutes remain: 65 + 35 minutes.
        List<StudySession> partial = List.of(sessionOn("S", "S1", today, 20));
        List<ScheduledBlock> partialBlocks = scheduler.generateDailySchedule(subjects, tasks, partial, student, from);
        equal(2, partialBlocks.size(), "remaining 100 minutes need two blocks");
        equal(65, partialBlocks.get(0).getDurationMinutes(), "first partial-goal block");
        equal(35, partialBlocks.get(1).getDurationMinutes(), "second partial-goal block");

        // One-hour goal, 20 minutes studied -> 40 minutes left.
        Student oneHour = new Student("STU", "Alex", 1.0, ThemeMode.LIGHT);
        List<ScheduledBlock> shortBlocks = scheduler.generateDailySchedule(subjects, tasks, partial, oneHour, from);
        equal(1, shortBlocks.size(), "single block fills remaining goal");
        equal(40, shortBlocks.get(0).getDurationMinutes(), "fills 40 remaining minutes");

        // Late-night boundaries.
        equal(0, scheduler.generateDailySchedule(subjects, tasks, List.of(), student,
                LocalDateTime.of(2026, 12, 15, 23, 50)).size(), "23:50 has no room before midnight");
        List<ScheduledBlock> late = scheduler.generateDailySchedule(subjects, tasks, List.of(), student,
                LocalDateTime.of(2026, 12, 15, 23, 40));
        equal(1, late.size(), "23:45 start gives one block");
        equal(15, late.get(0).getDurationMinutes(), "block clipped at midnight");
        equal(LocalDateTime.of(2026, 12, 16, 0, 0), late.get(0).getEnd(), "late block ends at midnight");

        // Completed tasks never scheduled.
        List<StudyTask> completedOnly = List.of(new StudyTask("C1", "S1", "Done task", "", Priority.HIGH, today,
                TaskStatus.COMPLETED, 60, null, LocalDateTime.now()));
        equal(0, scheduler.generateDailySchedule(subjects, completedOnly, List.of(), student, from).size(),
                "completed task not scheduled");
        equal(0, scheduler.generateDailySchedule(subjects, tasks, List.of(), null, from).size(), "null student safe");
    }

    private static void testProgress() throws Exception {
        ProgressService progress = new ProgressService();
        LocalDate today = LocalDate.of(2026, 12, 16); // Wednesday, week starts Monday 14 Dec
        Student student = new Student("STU", "Alex", 2.0, ThemeMode.LIGHT);
        List<Subject> subjects = List.of(subject("S1", Priority.HIGH, 5.0), subject("S2", Priority.LOW, 2.0));
        List<StudyTask> tasks = List.of(
                new StudyTask("T1", "S1", "Done today", "", Priority.HIGH, today, TaskStatus.COMPLETED, 30,
                        today.atTime(9, 0), LocalDateTime.now()),
                new StudyTask("T2", "S1", "Done yesterday", "", Priority.MEDIUM, today, TaskStatus.COMPLETED, 30,
                        today.minusDays(1).atTime(9, 0), LocalDateTime.now()),
                new StudyTask("T3", "S1", "Active", "", Priority.MEDIUM, today.plusDays(1), TaskStatus.IN_PROGRESS, 30),
                new StudyTask("T4", "S2", "Overdue", "", Priority.LOW, today.minusDays(1), TaskStatus.PENDING, 30),
                new StudyTask("T5", "S2", "Due today", "", Priority.LOW, today, TaskStatus.PENDING, 30));
        List<StudySession> sessions = List.of(
                sessionOn("A", "S1", today.minusDays(6), 60),
                sessionOn("B", "S1", today.minusDays(3), 120),
                sessionOn("C", "S2", today.minusDays(1), 60),
                sessionOn("D", "S1", today, 120));

        near(40.0, progress.getOverallCompletion(tasks), 0.001, "overall completion");
        near(0.0, progress.getOverallCompletion(List.of()), 0.001, "empty completion");
        Map<TaskStatus, Integer> counts = progress.getStatusCounts(tasks);
        equal(2, counts.get(TaskStatus.COMPLETED), "completed count");
        equal(1, counts.get(TaskStatus.IN_PROGRESS), "in progress count");
        equal(2, counts.get(TaskStatus.PENDING), "pending count");
        equal(3, progress.countOpenTasks(tasks), "open tasks");
        equal(1, progress.countOverdueTasks(tasks, today), "overdue tasks");
        equal(1, progress.countDueWithin(tasks, today, 0), "due today count");
        equal(2, progress.countDueWithin(tasks, today, 1), "due within one day");
        near(2.0, progress.getHoursOn(sessions, today), 0.001, "hours today");
        double[] daily = progress.getDailyHoursLast7Days(sessions, today);
        equal(7, daily.length, "seven daily buckets");
        nearArray(new double[]{1.0, 0.0, 0.0, 2.0, 0.0, 1.0, 2.0}, daily, 0.001, "rolling seven days");
        near(6.0, progress.getHoursInLast7Days(sessions, today), 0.001, "last 7 total");
        near(3.0, progress.getHoursThisWeek(sessions, today), 0.001, "this week Monday-Wednesday");
        near(6.0, progress.getTotalStudyHours(sessions), 0.001, "all-time total");
        equal(4, progress.getActiveDaysLast7Days(sessions, today), "active days");
        int[] completedByDay = progress.getTasksCompletedLast7Days(tasks, today);
        equal(7, completedByDay.length, "seven completion buckets");
        equal(1, completedByDay[5], "completed yesterday bucket");
        equal(1, completedByDay[6], "completed today bucket");
        equal(2, progress.countTasksCompletedThisWeek(tasks, today), "completed this week");
        equal(1, progress.countSessionsOn(sessions, today), "sessions today");

        List<SubjectProgress> bySubject = progress.getSubjectProgress(subjects, tasks, sessions, today);
        equal(2, bySubject.size(), "two subject progress rows");
        SubjectProgress first = bySubject.get(0);
        equal("S1", first.getSubject().getId(), "subject order preserved");
        equal(3, first.getTotalTasks(), "S1 total tasks");
        equal(2, first.getCompletedTasks(), "S1 completed tasks");
        near(66.6667, first.getCompletionPercent(), 0.001, "S1 completion percent");
        near(5.0, first.getHoursLast7Days(), 0.001, "S1 weekly hours");
        SubjectProgress second = bySubject.get(1);
        equal(0, second.getCompletedTasks(), "S2 completed tasks");
        near(0.0, second.getCompletionPercent(), 0.001, "S2 completion percent");
        near(1.0, second.getHoursLast7Days(), 0.001, "S2 weekly hours");

        ProductivityScore score = progress.calculateProductivityScore(student, subjects, tasks, sessions, today);
        near(16.0, score.getCompletionPoints(), 0.001, "completion points");
        near(3.0 / 7.0 * 30.0, score.getGoalPoints(), 0.001, "goal points");
        near(4.0 / 7.0 * 20.0, score.getConsistencyPoints(), 0.001, "consistency points");
        near(20.0 / 3.0, score.getDeadlinePoints(), 0.001, "deadline points");
        equal(47, score.getScore(), "productivity total score");
        equal("Needs focus", score.getGrade(), "score grade");

        ProductivityScore perfect = progress.calculateProductivityScore(student, subjects, List.of(),
                sessions.stream().filter(s -> s.getStartTime().toLocalDate().equals(today)).toList(), today);
        check(perfect.getScore() >= 0 && perfect.getScore() <= 100, "score bounded");
        for (int i = 0; i < 7; i++) {
            // sanity: no negative percentages
            check(progress.getDailyHoursLast7Days(sessions, today)[i] >= 0, "non-negative daily hours");
        }
    }

    private static void testNotifications() throws Exception {
        LocalDateTime now = LocalDateTime.of(2026, 12, 15, 10, 0);
        LocalDate today = now.toLocalDate();
        NotificationManager manager = new NotificationManager(new SchedulerService());
        Student student = new Student("STU", "Alex", 2.0, ThemeMode.LIGHT);
        Subject subject = subject("S1", Priority.HIGH, 5.0);
        List<StudyTask> tasks = List.of(
                new StudyTask("T1", "S1", "Overdue essay", "", Priority.HIGH, today.minusDays(2), TaskStatus.PENDING, 60),
                new StudyTask("T2", "S1", "Today lab", "", Priority.HIGH, today, TaskStatus.PENDING, 60),
                new StudyTask("T3", "S1", "Soon quiz", "", Priority.MEDIUM, today.plusDays(3), TaskStatus.PENDING, 45),
                new StudyTask("T4", "S1", "Far project", "", Priority.LOW, today.plusDays(10), TaskStatus.PENDING, 45),
                new StudyTask("T5", "S1", "Old done", "", Priority.LOW, today.minusDays(5), TaskStatus.COMPLETED, 30,
                        today.minusDays(4).atTime(10, 0), now));
        List<StudySession> sessions = List.of(sessionOn("S", "S1", today, 30));
        List<AppNotification> notifications = manager.buildNotifications(student, List.of(subject), tasks, sessions, now);
        equal(5, notifications.size(), "overdue + today + soon + goal + schedule");
        equal(AppNotification.Level.DANGER, notifications.get(0).getLevel(), "danger first");
        check(notifications.get(0).getTitle().contains("Overdue essay"), "overdue title");
        check(notifications.get(0).getMessage().contains("overdue by 2 days"), "overdue message");
        check(notifications.stream().noneMatch(n -> n.getTitle().contains("Far project")), "far task not notified");
        check(notifications.stream().noneMatch(n -> n.getTitle().contains("Old done")), "completed task not notified");
        check(notifications.stream().anyMatch(n -> n.getCategory().equals("Goal")
                && n.getLevel() == AppNotification.Level.INFO && n.getMessage().contains("1h 30m to go")),
                "goal progress message");
        AppNotification schedule = notifications.stream().filter(n -> n.getCategory().equals("Schedule"))
                .findFirst().orElseThrow();
        check(schedule.getMessage().contains("10:00–"), "schedule starts at now rounded quarter");
        for (int i = 1; i < notifications.size(); i++) {
            check(notifications.get(i - 1).getLevel().getSortOrder()
                    <= notifications.get(i).getLevel().getSortOrder(), "notifications severity-sorted");
        }

        // Goal met -> SUCCESS notification and no schedule block.
        List<StudySession> met = List.of(sessionOn("S", "S1", today, 120));
        List<AppNotification> metNotifications = manager.buildNotifications(student, List.of(subject), tasks, met, now);
        check(metNotifications.stream().anyMatch(n -> n.getLevel() == AppNotification.Level.SUCCESS
                && n.getTitle().equals("Daily goal reached")), "goal reached notification");
        check(metNotifications.stream().noneMatch(n -> n.getCategory().equals("Schedule")),
                "no next block when goal met");
        AppNotification goalDone = metNotifications.stream().filter(n -> n.getCategory().equals("Goal"))
                .findFirst().orElseThrow();
        check(goalDone.getMessage().contains("2.0 h of your 2.0 h goal"), "goal message amounts");

        // No tasks, no sessions -> goal + schedule absent, still goal in progress.
        List<AppNotification> empty = manager.buildNotifications(student, List.of(subject), List.of(), List.of(), now);
        equal(1, empty.size(), "only goal notification when nothing planned");
        check(empty.get(0).getMessage().contains("Start your first focus session"), "zero progress message");
    }

    private static void testCorruptFiles() throws Exception {
        Path dir = Files.createTempDirectory("ssp-corrupt-");
        try {
            Path data = dir.resolve("data");
            Files.createDirectories(data);
            Path subjects = data.resolve("subjects.csv");
            String badHeader = "wrong,header\n1,2\n";
            Files.writeString(subjects, badHeader, StandardCharsets.UTF_8);
            FileManager fm = new FileManager(data);
            expect(DataAccessException.class, fm::loadSubjects, "bad header rejected");
            equal(badHeader, Files.readString(subjects), "corrupt file untouched");
            check(!fm.isFreshInstall(), "existing file means not fresh");

            Files.writeString(subjects, "id,name,description,priority,weeklyStudyHours,colorHex,createdAt\n"
                    + "S1,Math,Desc,URGENT,3.0,#6366F1,2026-12-15T10:00:00\n", StandardCharsets.UTF_8);
            expect(DataAccessException.class, fm::loadSubjects, "bad enum value rejected");

            Files.writeString(subjects, "id,name,description,priority,weeklyStudyHours,colorHex,createdAt\n"
                    + "S1,Math,Desc,HIGH,3.0,#6366F1,2026-12-15T10:00:00\n", StandardCharsets.UTF_8);
            equal(1, fm.loadSubjects().size(), "valid file loads");

            Files.writeString(data.resolve("tasks.csv"), "id,subjectId\nT1,S1\n", StandardCharsets.UTF_8);
            expect(DataAccessException.class, fm::loadTasks, "old/partial task schema rejected");

            expect(DataAccessException.class, () -> new PlannerContext(data), "context reports corrupt data");
            String subjectsAfter = Files.readString(subjects, StandardCharsets.UTF_8);
            check(subjectsAfter.endsWith("2026-12-15T10:00:00\n"), "valid subjects file untouched by failed startup");
        } finally {
            deleteRecursively(dir);
        }
    }

    // ------------------------------------------------------------------ helpers

    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static void expect(Class<? extends Throwable> expected, ThrowingRunnable action, String message) {
        try {
            action.run();
        } catch (Throwable actual) {
            if (expected.isInstance(actual)) {
                return;
            }
            throw new AssertionError(message + ": expected " + expected.getSimpleName() + " but got "
                    + actual.getClass().getSimpleName() + " (" + actual.getMessage() + ")", actual);
        }
        throw new AssertionError(message + ": expected " + expected.getSimpleName() + " but nothing was thrown");
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void equal(Object expected, Object actual, String message) {
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + ": expected <" + expected + "> but was <" + actual + ">");
        }
    }

    private static void near(double expected, double actual, double tolerance, String message) {
        if (Double.isNaN(actual) || Math.abs(expected - actual) > tolerance) {
            throw new AssertionError(message + ": expected " + expected + " (±" + tolerance + ") but was " + actual);
        }
    }

    private static void nearArray(double[] expected, double[] actual, double tolerance, String message) {
        equal(expected.length, actual.length, message + " length");
        for (int i = 0; i < expected.length; i++) {
            near(expected[i], actual[i], tolerance, message + "[" + i + "]");
        }
    }

    private static void deleteRecursively(Path path) throws IOException {
        if (path == null || Files.notExists(path)) {
            return;
        }
        try (var stream = Files.walk(path)) {
            stream.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                }
            });
        }
    }
}
