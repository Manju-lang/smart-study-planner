package smartstudyplanner.service;

import smartstudyplanner.model.Student;
import smartstudyplanner.model.ThemeMode;
import smartstudyplanner.util.DataAccessException;
import smartstudyplanner.util.FileManager;
import smartstudyplanner.util.ValidationException;

import java.util.Optional;

/**
 * Loads and updates the single student profile (name, daily study goal and theme preference).
 */
public class StudentService {
    public static final String DEFAULT_ID = "STU-001";
    public static final String DEFAULT_NAME = "Student";
    public static final double DEFAULT_DAILY_GOAL_HOURS = 2.0;

    private final FileManager fileManager;
    private Student student;

    public StudentService(FileManager fileManager) throws DataAccessException {
        this.fileManager = fileManager;
        Optional<Student> loaded = fileManager.loadStudent();
        if (loaded.isPresent()) {
            this.student = loaded.get();
        } else {
            try {
                Student created = new Student(DEFAULT_ID, DEFAULT_NAME, DEFAULT_DAILY_GOAL_HOURS, ThemeMode.LIGHT);
                fileManager.saveStudent(created);
                this.student = created;
            } catch (ValidationException e) {
                throw new IllegalStateException("Default student profile is invalid.", e);
            }
        }
    }

    public Student getStudent() {
        return student.copy();
    }

    public Student updateProfile(String name, double dailyGoalHours) throws ValidationException, DataAccessException {
        Student candidate = new Student(student.getId(), name, dailyGoalHours, student.getTheme(),
                student.getCreatedAt());
        fileManager.saveStudent(candidate);
        student = candidate;
        return candidate.copy();
    }

    public Student updateTheme(ThemeMode theme) throws ValidationException, DataAccessException {
        Student candidate = new Student(student.getId(), student.getName(), student.getDailyGoalHours(), theme,
                student.getCreatedAt());
        fileManager.saveStudent(candidate);
        student = candidate;
        return candidate.copy();
    }
}
