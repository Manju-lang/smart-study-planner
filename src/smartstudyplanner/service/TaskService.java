package smartstudyplanner.service;

import smartstudyplanner.model.StudyTask;
import smartstudyplanner.model.TaskStatus;
import smartstudyplanner.util.DataAccessException;
import smartstudyplanner.util.FileManager;
import smartstudyplanner.util.ValidationException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * CRUD operations for study tasks. Tasks must reference an existing subject and are returned as copies.
 */
public class TaskService {
    private final FileManager fileManager;
    private final SubjectService subjectService;
    private final List<StudyTask> tasks = new ArrayList<>();

    public TaskService(FileManager fileManager, SubjectService subjectService) throws DataAccessException {
        this.fileManager = fileManager;
        this.subjectService = subjectService;
        tasks.addAll(fileManager.loadTasks());
    }

    public List<StudyTask> getAll() {
        List<StudyTask> copies = new ArrayList<>();
        for (StudyTask task : tasks) {
            copies.add(task.copy());
        }
        return List.copyOf(copies);
    }

    public Optional<StudyTask> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        for (StudyTask task : tasks) {
            if (task.getId().equals(id)) {
                return Optional.of(task.copy());
            }
        }
        return Optional.empty();
    }

    public List<StudyTask> getBySubject(String subjectId) {
        List<StudyTask> result = new ArrayList<>();
        if (subjectId == null) {
            return result;
        }
        for (StudyTask task : tasks) {
            if (subjectId.equals(task.getSubjectId())) {
                result.add(task.copy());
            }
        }
        return List.copyOf(result);
    }

    public StudyTask add(StudyTask task) throws ValidationException, DataAccessException {
        if (task == null) {
            throw new ValidationException("Task details are required.");
        }
        if (findById(task.getId()).isPresent()) {
            throw new ValidationException("A task with this ID already exists.");
        }
        ensureSubjectExists(task.getSubjectId());
        StudyTask stored = task.copy();
        normalizeCompletion(stored, null);
        tasks.add(stored);
        try {
            fileManager.saveTasks(tasks);
        } catch (DataAccessException e) {
            tasks.remove(tasks.size() - 1);
            throw e;
        }
        return stored.copy();
    }

    public StudyTask update(StudyTask updated) throws ValidationException, DataAccessException {
        if (updated == null) {
            throw new ValidationException("Task details are required.");
        }
        int index = indexOf(updated.getId());
        if (index < 0) {
            throw new ValidationException("This task no longer exists. Refresh and try again.");
        }
        ensureSubjectExists(updated.getSubjectId());
        StudyTask existing = tasks.get(index);
        LocalDateTime inheritedCompletion = updated.getCompletedAt() != null
                ? updated.getCompletedAt()
                : (existing.getStatus() == TaskStatus.COMPLETED ? existing.getCompletedAt() : null);
        StudyTask stored = new StudyTask(existing.getId(), updated.getSubjectId(), updated.getTitle(),
                updated.getDescription(), updated.getPriority(), updated.getDeadline(), updated.getStatus(),
                updated.getEstimatedMinutes(), inheritedCompletion, existing.getCreatedAt());
        normalizeCompletion(stored, existing);
        tasks.set(index, stored);
        try {
            fileManager.saveTasks(tasks);
        } catch (DataAccessException e) {
            tasks.set(index, existing);
            throw e;
        }
        return stored.copy();
    }

    public void delete(String id) throws ValidationException, DataAccessException {
        int index = indexOf(id);
        if (index < 0) {
            throw new ValidationException("This task no longer exists. Refresh and try again.");
        }
        StudyTask removed = tasks.remove(index);
        try {
            fileManager.saveTasks(tasks);
        } catch (DataAccessException e) {
            tasks.add(index, removed);
            throw e;
        }
    }

    /**
     * Removes all tasks of a subject as one persisted operation. Used by the cascade delete flow.
     */
    public int deleteBySubject(String subjectId) throws DataAccessException {
        List<StudyTask> before = new ArrayList<>(tasks);
        tasks.removeIf(task -> task.getSubjectId().equals(subjectId));
        int removed = before.size() - tasks.size();
        if (removed == 0) {
            return 0;
        }
        try {
            fileManager.saveTasks(tasks);
        } catch (DataAccessException e) {
            tasks.clear();
            tasks.addAll(before);
            throw e;
        }
        return removed;
    }

    private void normalizeCompletion(StudyTask candidate, StudyTask previous) {
        if (candidate.getStatus() == TaskStatus.COMPLETED) {
            LocalDateTime when = candidate.getCompletedAt();
            if (when == null && previous != null && previous.getStatus() == TaskStatus.COMPLETED) {
                when = previous.getCompletedAt();
            }
            try {
                candidate.changeStatus(TaskStatus.COMPLETED, when == null ? LocalDateTime.now() : when);
            } catch (ValidationException e) {
                throw new IllegalStateException("Validated task could not record completion time.", e);
            }
        } else if (candidate.getCompletedAt() != null) {
            try {
                candidate.changeStatus(candidate.getStatus(), LocalDateTime.now());
            } catch (ValidationException e) {
                throw new IllegalStateException("Validated task could not clear completion time.", e);
            }
        }
    }

    private void ensureSubjectExists(String subjectId) throws ValidationException {
        if (subjectService.findById(subjectId).isEmpty()) {
            throw new ValidationException("Select a valid subject for this task.");
        }
    }

    private int indexOf(String id) {
        if (id == null) {
            return -1;
        }
        for (int i = 0; i < tasks.size(); i++) {
            if (tasks.get(i).getId().equals(id)) {
                return i;
            }
        }
        return -1;
    }
}
