package smartstudyplanner.service;

import smartstudyplanner.model.StudySession;
import smartstudyplanner.util.DataAccessException;
import smartstudyplanner.util.FileManager;
import smartstudyplanner.util.ValidationException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Records and deletes completed study sessions. Session objects are immutable.
 */
public class SessionService {
    private final FileManager fileManager;
    private final SubjectService subjectService;
    private final List<StudySession> sessions = new ArrayList<>();

    public SessionService(FileManager fileManager, SubjectService subjectService) throws DataAccessException {
        this.fileManager = fileManager;
        this.subjectService = subjectService;
        sessions.addAll(fileManager.loadSessions());
    }

    public List<StudySession> getAll() {
        return List.copyOf(sessions);
    }

    public Optional<StudySession> findById(String id) {
        if (id == null) {
            return Optional.empty();
        }
        for (StudySession session : sessions) {
            if (session.getId().equals(id)) {
                return Optional.of(session);
            }
        }
        return Optional.empty();
    }

    public StudySession add(StudySession session) throws ValidationException, DataAccessException {
        if (session == null) {
            throw new ValidationException("Study session details are required.");
        }
        if (findById(session.getId()).isPresent()) {
            throw new ValidationException("A study session with this ID already exists.");
        }
        ensureSubjectExists(session.getSubjectId());
        sessions.add(session);
        try {
            fileManager.saveSessions(sessions);
        } catch (DataAccessException e) {
            sessions.remove(sessions.size() - 1);
            throw e;
        }
        return session;
    }

    public void delete(String id) throws ValidationException, DataAccessException {
        int index = indexOf(id);
        if (index < 0) {
            throw new ValidationException("This study session no longer exists. Refresh and try again.");
        }
        StudySession removed = sessions.remove(index);
        try {
            fileManager.saveSessions(sessions);
        } catch (DataAccessException e) {
            sessions.add(index, removed);
            throw e;
        }
    }

    public int deleteBySubject(String subjectId) throws DataAccessException {
        List<StudySession> before = new ArrayList<>(sessions);
        sessions.removeIf(session -> session.getSubjectId().equals(subjectId));
        int removed = before.size() - sessions.size();
        if (removed == 0) {
            return 0;
        }
        try {
            fileManager.saveSessions(sessions);
        } catch (DataAccessException e) {
            sessions.clear();
            sessions.addAll(before);
            throw e;
        }
        return removed;
    }

    private void ensureSubjectExists(String subjectId) throws ValidationException {
        if (subjectService.findById(subjectId).isEmpty()) {
            throw new ValidationException("Select a valid subject for this study session.");
        }
    }

    private int indexOf(String id) {
        if (id == null) {
            return -1;
        }
        for (int i = 0; i < sessions.size(); i++) {
            if (sessions.get(i).getId().equals(id)) {
                return i;
            }
        }
        return -1;
    }
}
