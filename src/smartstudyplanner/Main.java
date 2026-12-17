package smartstudyplanner;

import smartstudyplanner.service.PlannerContext;
import smartstudyplanner.web.WebServer;
import smartstudyplanner.util.DataAccessException;
import smartstudyplanner.util.FileManager;
import smartstudyplanner.util.ValidationException;

import java.nio.file.Path;

/**
 * Application entry point. Normal launch starts the local web server;
 * {@code --init-demo} rebuilds the demo data files and exits without opening a window.
 */
public final class Main {
    private Main() {
    }

    public static void main(String[] args) throws Exception {
        if (hasFlag(args, "--init-demo")) {
            runInitDemo();
            return;
        }
        if (hasFlag(args, "--help") || hasFlag(args, "-h")) {
            printUsage();
            return;
        }
        WebServer.main(args);
    }

    private static void runInitDemo() {
        Path dataDir = resolveDataDirectory();
        try {
            // Start from a clean folder so this command always produces a predictable demo data set.
            new FileManager(dataDir).deleteAllData();
            PlannerContext context = new PlannerContext(dataDir);
            context.resetDemoData();
            System.out.println("Demo data written to " + context.getDataDirectory().toAbsolutePath());
            System.out.println("  Subjects: " + context.getSubjectService().getAll().size());
            System.out.println("  Tasks:    " + context.getTaskService().getAll().size());
            System.out.println("  Sessions: " + context.getSessionService().getAll().size());
        } catch (DataAccessException | ValidationException e) {
            System.err.println("Could not initialise demo data: " + e.getMessage());
            System.exit(1);
        }
    }

    private static Path resolveDataDirectory() {
        String configured = System.getProperty("smartstudyplanner.dataDir");
        if (configured != null && !configured.isBlank()) {
            return Path.of(configured.trim());
        }
        return Path.of("data");
    }

    private static boolean hasFlag(String[] args, String flag) {
        if (args == null) {
            return false;
        }
        for (String arg : args) {
            if (flag.equalsIgnoreCase(arg)) {
                return true;
            }
        }
        return false;
    }

    private static void printUsage() {
        System.out.println("Smart Study Planner");
        System.out.println("Usage:");
        System.out.println("  run.bat");
        System.out.println("  java -cp out smartstudyplanner.Main");
        System.out.println("  java -cp out smartstudyplanner.Main --init-demo");
        System.out.println("Options:");
        System.out.println("  --init-demo   Replace the data folder with fresh demo subjects, tasks and sessions, then exit.");
        System.out.println("  --help        Show this message.");
        System.out.println("JVM property:");
        System.out.println("  -Dsmartstudyplanner.dataDir=<path>   Store CSV files in a different folder (default: ./data).");
    }
}
