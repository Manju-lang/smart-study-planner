package smartstudyplanner.service;

import smartstudyplanner.model.Subject;
import smartstudyplanner.util.DataAccessException;
import smartstudyplanner.util.FileManager;
import smartstudyplanner.util.ValidationException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * CRUD operations for subjects. The in-memory list is private; callers receive defensive copies.
 * Every mutation is persisted immediately, and the in-memory change is rolled back if saving fails.
 */
public class SubjectService {
    private final FileManager fileManager;
    private final List<Subject> subjects = new ArrayList<>();

    public SubjectService(FileManager fileManager) throws DataAccessException {
        this.fileManager = fileManager;
        subjects.addAll(fileManager.loadSubjects());
    }

    public List<Subject> getAll() {
        List<Subject> copies = new ArrayList<>();
        for (Subject subject : subjects) {
            copies.add(subject.copy());
        }
        return List.copyOf(copies);
    }

    public Optional<Subject> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        for (Subject subject : subjects) {
            if (subject.getId().equals(id)) {
                return Optional.of(subject.copy());
            }
        }
        return Optional.empty();
    }

    public Optional<Subject> findByName(String name) {
        if (name == null) {
            return Optional.empty();
        }
        String cleaned = name.trim();
        for (Subject subject : subjects) {
            if (subject.getName().equalsIgnoreCase(cleaned)) {
                return Optional.of(subject.copy());
            }
        }
        return Optional.empty();
    }

    public Subject add(Subject subject) throws ValidationException, DataAccessException {
        if (subject == null) {
            throw new ValidationException("Subject details are required.");
        }
        if (findById(subject.getId()).isPresent()) {
            throw new ValidationException("A subject with this ID already exists.");
        }
        ensureUniqueName(subject.getName(), null);
        Subject stored = subject.copy();
        subjects.add(stored);
        try {
            fileManager.saveSubjects(subjects);
        } catch (DataAccessException e) {
            subjects.remove(subjects.size() - 1);
            throw e;
        }
        return stored.copy();
    }

    public Subject update(Subject updated) throws ValidationException, DataAccessException {
        if (updated == null) {
            throw new ValidationException("Subject details are required.");
        }
        int index = indexOf(updated.getId());
        if (index < 0) {
            throw new ValidationException("This subject no longer exists. Refresh and try again.");
        }
        ensureUniqueName(updated.getName(), updated.getId());
        Subject existing = subjects.get(index);
        Subject stored = new Subject(existing.getId(), updated.getName(), updated.getDescription(),
                updated.getPriority(), updated.getWeeklyStudyHours(), updated.getColorHex(), existing.getCreatedAt());
        subjects.set(index, stored);
        try {
            fileManager.saveSubjects(subjects);
        } catch (DataAccessException e) {
            subjects.set(index, existing);
            throw e;
        }
        return stored.copy();
    }

    public void delete(String id) throws ValidationException, DataAccessException {
        int index = indexOf(id);
        if (index < 0) {
            throw new ValidationException("This subject no longer exists. Refresh and try again.");
        }
        Subject removed = subjects.remove(index);
        try {
            fileManager.saveSubjects(subjects);
        } catch (DataAccessException e) {
            subjects.add(index, removed);
            throw e;
        }
    }

    private void ensureUniqueName(String name, String excludedId) throws ValidationException {
        for (Subject subject : subjects) {
            if (subject.getId().equals(excludedId)) {
                continue;
            }
            if (subject.getName().equalsIgnoreCase(name)) {
                throw new ValidationException("A subject named \"" + name + "\" already exists.");
            }
        }
    }

    private int indexOf(String id) {
        if (id == null) {
            return -1;
        }
        for (int i = 0; i < subjects.size(); i++) {
            if (subjects.get(i).getId().equals(id)) {
                return i;
            }
        }
        return -1;
    }
}
