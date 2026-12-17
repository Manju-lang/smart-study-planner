package smartstudyplanner.util;

import smartstudyplanner.model.Priority;
import smartstudyplanner.model.Student;
import smartstudyplanner.model.StudySession;
import smartstudyplanner.model.StudyTask;
import smartstudyplanner.model.Subject;
import smartstudyplanner.model.TaskStatus;
import smartstudyplanner.model.ThemeMode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * CSV persistence gateway. Each save writes a temporary file and atomically replaces the target.
 * Malformed content raises DataAccessException instead of being silently discarded.
 */
public class FileManager {
    public static final String STUDENT_FILE = "student.csv";
    public static final String SUBJECTS_FILE = "subjects.csv";
    public static final String TASKS_FILE = "tasks.csv";
    public static final String SESSIONS_FILE = "sessions.csv";

    private static final List<String> STUDENT_HEADER =
            List.of("id", "name", "dailyGoalHours", "theme", "createdAt");
    private static final List<String> SUBJECT_HEADER =
            List.of("id", "name", "description", "priority", "weeklyStudyHours", "colorHex", "createdAt");
    private static final List<String> TASK_HEADER =
            List.of("id", "subjectId", "title", "description", "priority", "deadline", "status",
                    "estimatedMinutes", "completedAt", "createdAt");
    private static final List<String> SESSION_HEADER =
            List.of("id", "subjectId", "startTime", "endTime", "plannedMinutes", "durationSeconds", "createdAt");

    private final Path dataDir;

    public FileManager(Path dataDir) {
        this.dataDir = Objects.requireNonNull(dataDir, "dataDir").toAbsolutePath().normalize();
    }

    public Path getDataDir() {
        return dataDir;
    }

    public Path getStudentFile() {
        return dataDir.resolve(STUDENT_FILE);
    }

    public Path getSubjectsFile() {
        return dataDir.resolve(SUBJECTS_FILE);
    }

    public Path getTasksFile() {
        return dataDir.resolve(TASKS_FILE);
    }

    public Path getSessionsFile() {
        return dataDir.resolve(SESSIONS_FILE);
    }

    /**
     * A fresh install has none of the four data files. If even one exists, existing data is never reseeded.
     */
    public boolean isFreshInstall() {
        return Files.notExists(getStudentFile()) && Files.notExists(getSubjectsFile())
                && Files.notExists(getTasksFile()) && Files.notExists(getSessionsFile());
    }

    public void deleteAllData() throws DataAccessException {
        try {
            Files.deleteIfExists(getStudentFile());
            Files.deleteIfExists(getSubjectsFile());
            Files.deleteIfExists(getTasksFile());
            Files.deleteIfExists(getSessionsFile());
        } catch (IOException e) {
            throw new DataAccessException("Could not reset data files: " + e.getMessage(), e);
        }
    }

    public List<Subject> loadSubjects() throws DataAccessException {
        List<List<String>> rows = readRecords(getSubjectsFile(), SUBJECT_HEADER);
        List<Subject> subjects = new ArrayList<>();
        int record = 1;
        for (List<String> row : rows) {
            requireColumns(row, SUBJECT_HEADER.size(), SUBJECTS_FILE, record);
            try {
                subjects.add(new Subject(row.get(0), row.get(1), row.get(2), Priority.fromString(row.get(3)),
                        Double.parseDouble(row.get(4)), row.get(5), LocalDateTime.parse(row.get(6))));
            } catch (ValidationException | IllegalArgumentException | DateTimeParseException e) {
                throw invalidRecord(SUBJECTS_FILE, record, e);
            }
            record++;
        }
        return subjects;
    }

    public void saveSubjects(List<Subject> subjects) throws DataAccessException {
        List<List<String>> rows = new ArrayList<>();
        for (Subject subject : subjects) {
            rows.add(List.of(subject.getId(), subject.getName(), subject.getDescription(),
                    subject.getPriority().name(), Double.toString(subject.getWeeklyStudyHours()),
                    subject.getColorHex(), subject.getCreatedAt().toString()));
        }
        writeRecords(getSubjectsFile(), SUBJECT_HEADER, rows);
    }

    public List<StudyTask> loadTasks() throws DataAccessException {
        List<List<String>> rows = readRecords(getTasksFile(), TASK_HEADER);
        List<StudyTask> tasks = new ArrayList<>();
        int record = 1;
        for (List<String> row : rows) {
            requireColumns(row, TASK_HEADER.size(), TASKS_FILE, record);
            try {
                LocalDateTime completedAt = row.get(8).isEmpty() ? null : LocalDateTime.parse(row.get(8));
                tasks.add(new StudyTask(row.get(0), row.get(1), row.get(2), row.get(3),
                        Priority.fromString(row.get(4)), LocalDate.parse(row.get(5)),
                        TaskStatus.fromString(row.get(6)), Integer.parseInt(row.get(7)),
                        completedAt, LocalDateTime.parse(row.get(9))));
            } catch (ValidationException | IllegalArgumentException | DateTimeParseException e) {
                throw invalidRecord(TASKS_FILE, record, e);
            }
            record++;
        }
        return tasks;
    }

    public void saveTasks(List<StudyTask> tasks) throws DataAccessException {
        List<List<String>> rows = new ArrayList<>();
        for (StudyTask task : tasks) {
            rows.add(List.of(task.getId(), task.getSubjectId(), task.getTitle(), task.getDescription(),
                    task.getPriority().name(), task.getDeadline().toString(), task.getStatus().name(),
                    Integer.toString(task.getEstimatedMinutes()),
                    task.getCompletedAt() == null ? "" : task.getCompletedAt().toString(),
                    task.getCreatedAt().toString()));
        }
        writeRecords(getTasksFile(), TASK_HEADER, rows);
    }

    public List<StudySession> loadSessions() throws DataAccessException {
        List<List<String>> rows = readRecords(getSessionsFile(), SESSION_HEADER);
        List<StudySession> sessions = new ArrayList<>();
        int record = 1;
        for (List<String> row : rows) {
            requireColumns(row, SESSION_HEADER.size(), SESSIONS_FILE, record);
            try {
                sessions.add(new StudySession(row.get(0), row.get(1), LocalDateTime.parse(row.get(2)),
                        LocalDateTime.parse(row.get(3)), Integer.parseInt(row.get(4)),
                        Integer.parseInt(row.get(5)), LocalDateTime.parse(row.get(6))));
            } catch (ValidationException | IllegalArgumentException | DateTimeParseException e) {
                throw invalidRecord(SESSIONS_FILE, record, e);
            }
            record++;
        }
        return sessions;
    }

    public void saveSessions(List<StudySession> sessions) throws DataAccessException {
        List<List<String>> rows = new ArrayList<>();
        for (StudySession session : sessions) {
            rows.add(List.of(session.getId(), session.getSubjectId(), session.getStartTime().toString(),
                    session.getEndTime().toString(), Integer.toString(session.getPlannedMinutes()),
                    Integer.toString(session.getDurationSeconds()), session.getCreatedAt().toString()));
        }
        writeRecords(getSessionsFile(), SESSION_HEADER, rows);
    }

    public Optional<Student> loadStudent() throws DataAccessException {
        List<List<String>> rows = readRecords(getStudentFile(), STUDENT_HEADER);
        if (rows.isEmpty()) {
            return Optional.empty();
        }
        if (rows.size() > 1) {
            throw new DataAccessException("Invalid " + STUDENT_FILE + ": expected a single student profile.");
        }
        List<String> row = rows.get(0);
        requireColumns(row, STUDENT_HEADER.size(), STUDENT_FILE, 1);
        try {
            return Optional.of(new Student(row.get(0), row.get(1), Double.parseDouble(row.get(2)),
                    ThemeMode.fromString(row.get(3)), LocalDateTime.parse(row.get(4))));
        } catch (ValidationException | IllegalArgumentException | DateTimeParseException e) {
            throw invalidRecord(STUDENT_FILE, 1, e);
        }
    }

    public void saveStudent(Student student) throws DataAccessException {
        List<String> row = List.of(student.getId(), student.getName(),
                Double.toString(student.getDailyGoalHours()), student.getTheme().name(),
                student.getCreatedAt().toString());
        writeRecords(getStudentFile(), STUDENT_HEADER, List.of(row));
    }

    private List<List<String>> readRecords(Path file, List<String> expectedHeader) throws DataAccessException {
        if (Files.notExists(file)) {
            return new ArrayList<>();
        }
        String content;
        try {
            content = Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new DataAccessException("Could not read " + file.getFileName() + ": " + e.getMessage(), e);
        }
        List<List<String>> records = CsvUtil.parse(content);
        if (records.isEmpty()) {
            return new ArrayList<>();
        }
        List<String> header = records.get(0);
        if (!header.equals(expectedHeader)) {
            throw new DataAccessException("Unexpected columns in " + file.getFileName()
                    + ". Expected: " + String.join(", ", expectedHeader) + ".");
        }
        return new ArrayList<>(records.subList(1, records.size()));
    }

    private void requireColumns(List<String> row, int expected, String fileName, int record) throws DataAccessException {
        if (row.size() != expected) {
            throw new DataAccessException("Invalid " + fileName + " record " + record + ": expected "
                    + expected + " columns but found " + row.size() + ".");
        }
    }

    private DataAccessException invalidRecord(String fileName, int record, Exception cause) {
        return new DataAccessException("Invalid data in " + fileName + " record " + record + ": "
                + cause.getMessage(), cause);
    }

    private void writeRecords(Path file, List<String> header, List<List<String>> rows) throws DataAccessException {
        Path temp = null;
        try {
            Files.createDirectories(dataDir);
            temp = Files.createTempFile(dataDir, file.getFileName().toString() + "-", ".tmp");
            StringBuilder content = new StringBuilder();
            content.append(CsvUtil.encodeRow(header)).append('\n');
            for (List<String> row : rows) {
                content.append(CsvUtil.encodeRow(row)).append('\n');
            }
            Files.writeString(temp, content.toString(), StandardCharsets.UTF_8,
                    StandardOpenOption.TRUNCATE_EXISTING);
            moveIntoPlace(temp, file);
            temp = null;
        } catch (IOException e) {
            throw new DataAccessException("Could not save " + file.getFileName() + ": " + e.getMessage(), e);
        } finally {
            if (temp != null) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException ignored) {
                    // A leftover temp file is harmless; the real data file is unaffected.
                }
            }
        }
    }

    /**
     * Replaces the target file with the fully written temporary file. Cloud-synced folders such as
     * OneDrive can briefly lock a file that is being synced, so atomic replacement is retried and
     * then downgraded to a regular replace if the filesystem or lock refuses an atomic move.
     */
    private void moveIntoPlace(Path temp, Path target) throws IOException {
        IOException lastFailure = null;
        for (int attempt = 1; attempt <= 4; attempt++) {
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
                return;
            } catch (AtomicMoveNotSupportedException e) {
                lastFailure = e;
                break;
            } catch (IOException e) {
                lastFailure = e;
                pauseBeforeRetry(attempt);
            }
        }
        for (int attempt = 1; attempt <= 4; attempt++) {
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (IOException e) {
                lastFailure = e;
                pauseBeforeRetry(attempt);
            }
        }
        throw lastFailure != null ? lastFailure : new IOException("Could not replace " + target.getFileName());
    }

    private void pauseBeforeRetry(int attempt) throws IOException {
        try {
            Thread.sleep(40L * attempt);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while saving data.", e);
        }
    }
}
