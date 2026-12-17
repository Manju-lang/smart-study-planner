package smartstudyplanner.service;

import smartstudyplanner.util.DataAccessException;
import smartstudyplanner.util.FileManager;
import smartstudyplanner.util.NotificationManager;

import java.nio.file.Path;

/**
 * Application composition root. Owns persistence and stateless services, and coordinates cross-service actions.
 */
public class PlannerContext {
    private final FileManager fileManager;
    private final SchedulerService schedulerService;
    private final ProgressService progressService;
    private final NotificationManager notificationManager;

    private SubjectService subjectService;
    private TaskService taskService;
    private SessionService sessionService;
    private StudentService studentService;

    public PlannerContext(Path dataDir) throws DataAccessException, smartstudyplanner.util.ValidationException {
        this.fileManager = new FileManager(dataDir);
        this.schedulerService = new SchedulerService();
        this.progressService = new ProgressService();
        this.notificationManager = new NotificationManager(schedulerService);

        boolean freshInstall = fileManager.isFreshInstall();
        loadServices();
        if (freshInstall) {
            DemoDataService.seed(this);
        }
    }

    private void loadServices() throws DataAccessException {
        subjectService = new SubjectService(fileManager);
        taskService = new TaskService(fileManager, subjectService);
        sessionService = new SessionService(fileManager, subjectService);
        studentService = new StudentService(fileManager);
    }

    public FileManager getFileManager() {
        return fileManager;
    }

    public Path getDataDirectory() {
        return fileManager.getDataDir();
    }

    public SubjectService getSubjectService() {
        return subjectService;
    }

    public TaskService getTaskService() {
        return taskService;
    }

    public SessionService getSessionService() {
        return sessionService;
    }

    public StudentService getStudentService() {
        return studentService;
    }

    public SchedulerService getSchedulerService() {
        return schedulerService;
    }

    public ProgressService getProgressService() {
        return progressService;
    }

    public NotificationManager getNotificationManager() {
        return notificationManager;
    }

    /**
     * Deletes a subject together with all of its tasks and sessions after removing dependent records first.
     */
    public void deleteSubjectCascade(String subjectId) throws smartstudyplanner.util.ValidationException,
            DataAccessException {
        if (subjectService.findById(subjectId).isEmpty()) {
            throw new smartstudyplanner.util.ValidationException(
                    "This subject no longer exists. Refresh and try again.");
        }
        taskService.deleteBySubject(subjectId);
        sessionService.deleteBySubject(subjectId);
        subjectService.delete(subjectId);
    }

    /**
     * Replaces all persisted data with a freshly generated demo dataset.
     */
    public void resetDemoData() throws DataAccessException, smartstudyplanner.util.ValidationException {
        fileManager.deleteAllData();
        loadServices();
        DemoDataService.seed(this);
    }
}
