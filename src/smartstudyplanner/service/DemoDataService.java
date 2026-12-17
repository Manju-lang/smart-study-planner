package smartstudyplanner.service;

import smartstudyplanner.model.Priority;
import smartstudyplanner.model.StudySession;
import smartstudyplanner.model.StudyTask;
import smartstudyplanner.model.Subject;
import smartstudyplanner.model.TaskStatus;
import smartstudyplanner.util.DataAccessException;
import smartstudyplanner.util.ValidationException;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Creates a realistic, date-relative demo dataset on a fresh install or when the student resets demo data.
 */
public final class DemoDataService {
    private DemoDataService() {
    }

    public static void seed(PlannerContext context) throws ValidationException, DataAccessException {
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = now.toLocalDate();

        SubjectService subjects = context.getSubjectService();
        TaskService tasks = context.getTaskService();
        SessionService sessions = context.getSessionService();

        subjects.add(new Subject("SUB-001", "Data Structures",
                "Arrays, linked lists, trees, graphs and algorithm analysis.",
                Priority.HIGH, 3.0, "#6366F1", now.minusDays(30)));
        subjects.add(new Subject("SUB-002", "Operating Systems",
                "Processes, scheduling, memory management and file systems.",
                Priority.HIGH, 3.0, "#0EA5E9", now.minusDays(30)));
        subjects.add(new Subject("SUB-003", "Database Systems",
                "Relational modelling, SQL queries, normalization and transactions.",
                Priority.MEDIUM, 2.5, "#10B981", now.minusDays(29)));
        subjects.add(new Subject("SUB-004", "Computer Networks",
                "OSI layers, routing, TCP/IP and network security basics.",
                Priority.MEDIUM, 1.5, "#F59E0B", now.minusDays(29)));
        subjects.add(new Subject("SUB-005", "Discrete Mathematics",
                "Logic, proofs, combinatorics, relations and graph theory.",
                Priority.LOW, 1.0, "#EC4899", now.minusDays(28)));

        LocalDateTime taskCreated = now.minusDays(12);
        tasks.add(new StudyTask("TSK-001", "SUB-001", "Graph traversal assignment",
                "Implement breadth-first and depth-first search and compare their time complexity.",
                Priority.HIGH, today.plusDays(1), TaskStatus.IN_PROGRESS, 90, null, taskCreated));
        tasks.add(new StudyTask("TSK-002", "SUB-001", "Balanced trees lab",
                "Code AVL rotations and test insertion order cases.",
                Priority.MEDIUM, today.plusDays(6), TaskStatus.PENDING, 90, null, taskCreated));
        tasks.add(new StudyTask("TSK-003", "SUB-001", "Hashing quiz revision",
                "Review collision resolution strategies and solve the practice quiz.",
                Priority.LOW, today.minusDays(1), TaskStatus.COMPLETED, 45,
                today.minusDays(1).atTime(18, 30), taskCreated));
        tasks.add(new StudyTask("TSK-004", "SUB-002", "CPU scheduling worksheet",
                "Solve SJF, Round Robin and priority scheduling problems.",
                Priority.HIGH, today, TaskStatus.PENDING, 60, null, taskCreated));
        tasks.add(new StudyTask("TSK-005", "SUB-002", "Deadlock case study",
                "Analyse the resource allocation graph and propose a prevention strategy.",
                Priority.MEDIUM, today.minusDays(2), TaskStatus.IN_PROGRESS, 75, null, taskCreated));
        tasks.add(new StudyTask("TSK-006", "SUB-002", "Virtual memory summary",
                "Write a one-page summary of paging, segmentation and page replacement.",
                Priority.LOW, today.plusDays(8), TaskStatus.PENDING, 45, null, taskCreated));
        tasks.add(new StudyTask("TSK-007", "SUB-003", "Normalization exercise",
                "Normalize the given relation up to third normal form and justify each step.",
                Priority.HIGH, today.plusDays(2), TaskStatus.PENDING, 60, null, taskCreated));
        tasks.add(new StudyTask("TSK-008", "SUB-003", "SQL joins practice set",
                "Complete ten join queries using the sample university schema.",
                Priority.MEDIUM, today.plusDays(5), TaskStatus.PENDING, 60, null, taskCreated));
        tasks.add(new StudyTask("TSK-009", "SUB-003", "ER diagram for library system",
                "Design an ER model with cardinality constraints for a city library.",
                Priority.MEDIUM, today.minusDays(1), TaskStatus.COMPLETED, 75,
                today.minusDays(2).atTime(17, 45), taskCreated));
        tasks.add(new StudyTask("TSK-010", "SUB-004", "Subnetting problem set",
                "Create an addressing plan for six subnets and verify broadcast addresses.",
                Priority.HIGH, today.plusDays(3), TaskStatus.PENDING, 70, null, taskCreated));
        tasks.add(new StudyTask("TSK-011", "SUB-004", "OSI model flash cards",
                "Make a one-page revision sheet for all seven OSI layers.",
                Priority.LOW, today.minusDays(6), TaskStatus.COMPLETED, 35,
                today.minusDays(4).atTime(19, 0), taskCreated));
        tasks.add(new StudyTask("TSK-012", "SUB-005", "Proof techniques worksheet",
                "Complete direct, contrapositive and induction proofs.",
                Priority.MEDIUM, today.plusDays(4), TaskStatus.PENDING, 60, null, taskCreated));
        tasks.add(new StudyTask("TSK-013", "SUB-005", "Logic puzzles revision",
                "Review propositional equivalences using the past-paper puzzles.",
                Priority.LOW, today.plusDays(9), TaskStatus.PENDING, 40, null, taskCreated));

        int sessionNumber = 1;
        sessionNumber = addSession(sessions, sessionNumber, "SUB-001", today.minusDays(6).atTime(18, 0), 45);
        sessionNumber = addSession(sessions, sessionNumber, "SUB-002", today.minusDays(6).atTime(19, 15), 30);
        sessionNumber = addSession(sessions, sessionNumber, "SUB-003", today.minusDays(5).atTime(17, 30), 50);
        sessionNumber = addSession(sessions, sessionNumber, "SUB-001", today.minusDays(4).atTime(18, 0), 40);
        sessionNumber = addSession(sessions, sessionNumber, "SUB-004", today.minusDays(4).atTime(19, 0), 20);
        sessionNumber = addSession(sessions, sessionNumber, "SUB-002", today.minusDays(3).atTime(17, 0), 55);
        sessionNumber = addSession(sessions, sessionNumber, "SUB-005", today.minusDays(3).atTime(18, 15), 25);
        sessionNumber = addSession(sessions, sessionNumber, "SUB-003", today.minusDays(2).atTime(18, 0), 45);
        sessionNumber = addSession(sessions, sessionNumber, "SUB-001", today.minusDays(2).atTime(19, 0), 30);
        sessionNumber = addSession(sessions, sessionNumber, "SUB-004", today.minusDays(1).atTime(17, 0), 35);
        sessionNumber = addSession(sessions, sessionNumber, "SUB-002", today.minusDays(1).atTime(18, 0), 40);
        sessionNumber = addSession(sessions, sessionNumber, "SUB-005", today.minusDays(1).atTime(19, 0), 20);

        LocalDateTime todayStart = now.minusMinutes(35);
        if (todayStart.toLocalDate().equals(today)) {
            addSession(sessions, sessionNumber, "SUB-003", todayStart, 30);
        }
    }

    private static int addSession(SessionService sessions, int number, String subjectId, LocalDateTime start,
                                  int minutes) throws ValidationException, DataAccessException {
        String id = String.format("SES-%03d", number);
        LocalDateTime end = start.plusMinutes(minutes);
        sessions.add(new StudySession(id, subjectId, start, end, minutes, minutes * 60, end));
        return number + 1;
    }
}
