package smartstudyplanner.model;

/**
 * Contract for domain objects that carry a priority level.
 * Subject and StudyTask implement this interface, allowing the scheduler to treat them uniformly.
 */
public interface Prioritizable {
    Priority getPriority();

    default int getPriorityWeight() {
        Priority priority = getPriority();
        return priority == null ? 0 : priority.getWeight();
    }
}
