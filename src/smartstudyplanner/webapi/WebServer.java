package smartstudyplanner.web;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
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
import smartstudyplanner.util.DataAccessException;
import smartstudyplanner.util.IdGenerator;
import smartstudyplanner.util.ValidationException;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class WebServer {
    private static final Logger LOGGER = Logger.getLogger(WebServer.class.getName());
    private static final int MAX_REQUEST_BYTES = 1_048_576;

    private final PlannerContext context;
    private final Path webRoot;

    private WebServer(PlannerContext context, Path webRoot) {
        this.context = context;
        this.webRoot = webRoot.toAbsolutePath().normalize();
    }

    public static void main(String[] args) throws Exception {
        Path dataDirectory = Path.of(System.getProperty("smartstudyplanner.dataDir", "data"));
        Path webDirectory = Path.of(System.getProperty("smartstudyplanner.webDir", "web"));
        int port = Integer.parseInt(System.getProperty("smartstudyplanner.port", "8080"));
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("Port must be between 1 and 65535.");
        }

        PlannerContext context = new PlannerContext(dataDirectory);
        WebServer application = new WebServer(context, webDirectory);
        HttpServer server = HttpServer.create(
                new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0);
        server.createContext("/", application::handle);
        ExecutorService executor = Executors.newFixedThreadPool(8);
        server.setExecutor(executor);
        server.start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            server.stop(0);
            executor.shutdownNow();
        }, "smart-study-planner-shutdown"));
        System.out.println("Smart Study Planner is ready at http://127.0.0.1:" + port + "/");
        System.out.println("Data directory: " + context.getDataDirectory());
    }

    private void handle(HttpExchange exchange) throws IOException {
        setSecurityHeaders(exchange.getResponseHeaders());
        String path = exchange.getRequestURI().getPath();
        try {
            if (path.startsWith("/api/")) {
                synchronized (context) {
                    handleApi(exchange, path);
                }
            } else {
                serveStatic(exchange, path);
            }
        } catch (ValidationException e) {
            sendJson(exchange, 400, error(e.getMessage()));
        } catch (DataAccessException e) {
            LOGGER.log(Level.SEVERE, "Data operation failed for " + path, e);
            sendJson(exchange, 500, error(e.getMessage()));
        } catch (IllegalArgumentException e) {
            sendJson(exchange, 400, error(e.getMessage()));
        } catch (IOException e) {
            throw e;
        } catch (RuntimeException e) {
            LOGGER.log(Level.SEVERE, "Request failed for " + path, e);
            sendJson(exchange, 500, error("The request could not be completed. Check the server log for details."));
        } finally {
            exchange.close();
        }
    }

    private void handleApi(HttpExchange exchange, String path)
            throws IOException, ValidationException, DataAccessException {
        String method = exchange.getRequestMethod();
        if ("GET".equals(method) && "/api/state".equals(path)) {
            sendJson(exchange, 200, buildState());
            return;
        }
        if ("GET".equals(method) && "/api/schedule".equals(path)) {
            sendJson(exchange, 200, buildSchedule());
            return;
        }
        if ("/api/subjects".equals(path)) {
            if ("POST".equals(method)) {
                Map<String, Object> body = readJson(exchange);
                Subject created = new Subject(IdGenerator.nextId("SUB"), string(body, "name"),
                        optionalString(body, "description"), priority(body), decimal(body, "weeklyStudyHours"),
                        string(body, "colorHex"));
                sendJson(exchange, 201, subjectMap(context.getSubjectService().add(created)));
            } else if ("GET".equals(method)) {
                sendJson(exchange, 200, context.getSubjectService().getAll().stream()
                        .map(WebServer::subjectMap).toList());
            } else {
                methodNotAllowed(exchange, "GET, POST");
            }
            return;
        }
        if (path.startsWith("/api/subjects/")) {
            String id = pathId(path, "/api/subjects/");
            if ("PUT".equals(method)) {
                Map<String, Object> body = readJson(exchange);
                Subject existing = context.getSubjectService().findById(id)
                        .orElseThrow(() -> new ValidationException("This subject no longer exists. Refresh and try again."));
                Subject updated = new Subject(existing.getId(), string(body, "name"),
                        optionalString(body, "description"), priority(body), decimal(body, "weeklyStudyHours"),
                        string(body, "colorHex"), existing.getCreatedAt());
                sendJson(exchange, 200, subjectMap(context.getSubjectService().update(updated)));
            } else if ("DELETE".equals(method)) {
                context.deleteSubjectCascade(id);
                sendJson(exchange, 200, Map.of("deleted", true));
            } else {
                methodNotAllowed(exchange, "PUT, DELETE");
            }
            return;
        }
        if ("/api/tasks".equals(path)) {
            if ("POST".equals(method)) {
                Map<String, Object> body = readJson(exchange);
                StudyTask task = new StudyTask(IdGenerator.nextId("TSK"), string(body, "subjectId"),
                        string(body, "title"), optionalString(body, "description"), priority(body),
                        date(body, "deadline"), status(body), integer(body, "estimatedMinutes"));
                sendJson(exchange, 201, taskMap(context.getTaskService().add(task)));
            } else if ("GET".equals(method)) {
                sendJson(exchange, 200, context.getTaskService().getAll().stream()
                        .map(WebServer::taskMap).toList());
            } else {
                methodNotAllowed(exchange, "GET, POST");
            }
            return;
        }
        if (path.startsWith("/api/tasks/")) {
            String prefix = "/api/tasks/";
            boolean statusRoute = path.endsWith("/status");
            String idPath = statusRoute ? path.substring(0, path.length() - "/status".length()) : path;
            String id = pathId(idPath, prefix);
            StudyTask existing = context.getTaskService().findById(id)
                    .orElseThrow(() -> new ValidationException("This task no longer exists. Refresh and try again."));
            if ("PATCH".equals(method) && statusRoute) {
                Map<String, Object> body = readJson(exchange);
                StudyTask updated = new StudyTask(existing.getId(), existing.getSubjectId(), existing.getTitle(),
                        existing.getDescription(), existing.getPriority(), existing.getDeadline(),
                        TaskStatus.fromString(string(body, "status")), existing.getEstimatedMinutes(),
                        existing.getCompletedAt(), existing.getCreatedAt());
                sendJson(exchange, 200, taskMap(context.getTaskService().update(updated)));
            } else if ("PUT".equals(method)) {
                Map<String, Object> body = readJson(exchange);
                StudyTask updated = new StudyTask(existing.getId(), string(body, "subjectId"),
                        string(body, "title"), optionalString(body, "description"), priority(body),
                        date(body, "deadline"), status(body), integer(body, "estimatedMinutes"),
                        existing.getCompletedAt(), existing.getCreatedAt());
                sendJson(exchange, 200, taskMap(context.getTaskService().update(updated)));
            } else if ("DELETE".equals(method) && !statusRoute) {
                context.getTaskService().delete(id);
                sendJson(exchange, 200, Map.of("deleted", true));
            } else {
                methodNotAllowed(exchange, "GET, PUT, PATCH, DELETE");
            }
            return;
        }
        if ("POST".equals(method) && "/api/sessions".equals(path)) {
            Map<String, Object> body = readJson(exchange);
            int durationSeconds = integer(body, "durationSeconds");
            int plannedMinutes = integer(body, "plannedMinutes");
            LocalDateTime end = LocalDateTime.now();
            LocalDateTime start = end.minusSeconds(durationSeconds);
            StudySession session = new StudySession(IdGenerator.nextId("SES"), string(body, "subjectId"),
                    start, end, plannedMinutes, durationSeconds, end);
            sendJson(exchange, 201, sessionMap(context.getSessionService().add(session)));
            return;
        }
        if ("PUT".equals(method) && "/api/profile".equals(path)) {
            Map<String, Object> body = readJson(exchange);
            Student updated = context.getStudentService().updateProfile(string(body, "name"),
                    decimal(body, "dailyGoalHours"));
            sendJson(exchange, 200, studentMap(updated));
            return;
        }
        if ("PATCH".equals(method) && "/api/profile/theme".equals(path)) {
            Map<String, Object> body = readJson(exchange);
            ThemeMode theme;
            try {
                theme = ThemeMode.valueOf(string(body, "theme").toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw new ValidationException("Theme must be LIGHT or DARK.");
            }
            sendJson(exchange, 200, studentMap(context.getStudentService().updateTheme(theme)));
            return;
        }
        sendJson(exchange, 404, error("API endpoint not found."));
    }

    private Map<String, Object> buildState() {
        LocalDate today = LocalDate.now();
        List<Subject> subjects = context.getSubjectService().getAll();
        List<StudyTask> tasks = context.getTaskService().getAll();
        List<StudySession> sessions = context.getSessionService().getAll();
        var progress = context.getProgressService();

        List<Map<String, Object>> daily = new ArrayList<>();
        double[] dailyHours = progress.getDailyHoursLast7Days(sessions, today);
        int[] completed = progress.getTasksCompletedLast7Days(tasks, today);
        for (int i = 0; i < 7; i++) {
            LocalDate date = today.minusDays(6L - i);
            daily.add(Map.of("date", date.toString(),
                    "day", date.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                    "hours", dailyHours[i], "completedTasks", completed[i]));
        }

        ProductivityScore productivity = progress.calculateProductivityScore(
                context.getStudentService().getStudent(), subjects, tasks, sessions, today);
        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("totalTasks", tasks.size());
        metrics.put("openTasks", progress.countOpenTasks(tasks));
        metrics.put("completedTasks", tasks.stream().filter(task -> task.getStatus().isCompleted()).count());
        metrics.put("overdueTasks", progress.countOverdueTasks(tasks, today));
        metrics.put("completionPercent", progress.getOverallCompletion(tasks));
        metrics.put("todayHours", progress.getHoursOn(sessions, today));
        metrics.put("weeklyHours", progress.getHoursInLast7Days(sessions, today));
        metrics.put("thisWeekHours", progress.getHoursThisWeek(sessions, today));
        metrics.put("weeklyCompletedTasks", progress.countTasksCompletedThisWeek(tasks, today));
        metrics.put("activeDays", progress.getActiveDaysLast7Days(sessions, today));
        metrics.put("productivityScore", productivity.getScore());
        metrics.put("productivityGrade", productivity.getGrade());
        metrics.put("completionPoints", productivity.getCompletionPoints());
        metrics.put("goalPoints", productivity.getGoalPoints());
        metrics.put("consistencyPoints", productivity.getConsistencyPoints());
        metrics.put("deadlinePoints", productivity.getDeadlinePoints());
        metrics.put("daily", daily);
        metrics.put("subjects", progress.getSubjectProgress(subjects, tasks, sessions, today).stream()
                .map(WebServer::subjectProgressMap).toList());

        Map<String, Object> state = new LinkedHashMap<>();
        state.put("today", today.toString());
        state.put("student", studentMap(context.getStudentService().getStudent()));
        state.put("subjects", subjects.stream().map(WebServer::subjectMap).toList());
        state.put("tasks", tasks.stream().map(WebServer::taskMap).toList());
        state.put("sessions", sessions.stream().map(WebServer::sessionMap).toList());
        state.put("metrics", metrics);
        return state;
    }

    private Map<String, Object> buildSchedule() {
        LocalDateTime now = LocalDateTime.now();
        List<ScheduledBlock> blocks = context.getSchedulerService().generateDailySchedule(
                context.getSubjectService().getAll(), context.getTaskService().getAll(),
                context.getSessionService().getAll(), context.getStudentService().getStudent(), now);
        List<Recommendation> recommendations = context.getSchedulerService().getRecommendations(
                context.getSubjectService().getAll(), context.getTaskService().getAll(),
                context.getSessionService().getAll(), now.toLocalDate());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("generatedAt", now.toString());
        result.put("blocks", blocks.stream().map(WebServer::blockMap).toList());
        result.put("recommendations", recommendations.stream().map(WebServer::recommendationMap).toList());
        return result;
    }

    private void serveStatic(HttpExchange exchange, String requestPath) throws IOException {
        if (!"GET".equals(exchange.getRequestMethod()) && !"HEAD".equals(exchange.getRequestMethod())) {
            methodNotAllowed(exchange, "GET, HEAD");
            return;
        }
        if (requestPath.equals("/")) {
            requestPath = "/index.html";
        }
        Path file = webRoot.resolve(requestPath.substring(1)).normalize();
        if (!file.startsWith(webRoot) || !Files.isRegularFile(file)) {
            sendJson(exchange, 404, error("Page not found."));
            return;
        }
        String mime = mimeType(file);
        byte[] content = Files.readAllBytes(file);
        Headers headers = exchange.getResponseHeaders();
        headers.set("Content-Type", mime);
        headers.set("Cache-Control", "no-store");
        if ("HEAD".equals(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(200, -1);
        } else {
            exchange.sendResponseHeaders(200, content.length);
            exchange.getResponseBody().write(content);
        }
    }

    private Map<String, Object> readJson(HttpExchange exchange) throws IOException {
        byte[] bytes = exchange.getRequestBody().readNBytes(MAX_REQUEST_BYTES + 1);
        if (bytes.length > MAX_REQUEST_BYTES) {
            throw new IllegalArgumentException("Request body is too large.");
        }
        Object value = Json.parse(new String(bytes, StandardCharsets.UTF_8));
        if (!(value instanceof Map<?, ?> raw)) {
            throw new IllegalArgumentException("Request body must be a JSON object.");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : raw.entrySet()) {
            if (!(entry.getKey() instanceof String key)) {
                throw new IllegalArgumentException("Request body contains an invalid key.");
            }
            body.put(key, entry.getValue());
        }
        return body;
    }

    private static Map<String, Object> subjectMap(Subject subject) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("id", subject.getId());
        value.put("name", subject.getName());
        value.put("description", subject.getDescription());
        value.put("priority", subject.getPriority().name());
        value.put("priorityLabel", subject.getPriority().getLabel());
        value.put("weeklyStudyHours", subject.getWeeklyStudyHours());
        value.put("colorHex", subject.getColorHex());
        value.put("createdAt", subject.getCreatedAt().toString());
        return value;
    }

    private static Map<String, Object> taskMap(StudyTask task) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("id", task.getId());
        value.put("subjectId", task.getSubjectId());
        value.put("title", task.getTitle());
        value.put("description", task.getDescription());
        value.put("priority", task.getPriority().name());
        value.put("priorityLabel", task.getPriority().getLabel());
        value.put("deadline", task.getDeadline().toString());
        value.put("status", task.getStatus().name());
        value.put("statusLabel", task.getStatus().getLabel());
        value.put("estimatedMinutes", task.getEstimatedMinutes());
        value.put("completedAt", task.getCompletedAt() == null ? null : task.getCompletedAt().toString());
        value.put("createdAt", task.getCreatedAt().toString());
        return value;
    }

    private static Map<String, Object> sessionMap(StudySession session) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("id", session.getId());
        value.put("subjectId", session.getSubjectId());
        value.put("startTime", session.getStartTime().toString());
        value.put("endTime", session.getEndTime().toString());
        value.put("plannedMinutes", session.getPlannedMinutes());
        value.put("durationSeconds", session.getDurationSeconds());
        value.put("createdAt", session.getCreatedAt().toString());
        return value;
    }

    private static Map<String, Object> studentMap(Student student) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("id", student.getId());
        value.put("name", student.getName());
        value.put("initials", student.getInitials());
        value.put("dailyGoalHours", student.getDailyGoalHours());
        value.put("theme", student.getTheme().name());
        return value;
    }

    private static Map<String, Object> subjectProgressMap(SubjectProgress progress) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("subjectId", progress.getSubject().getId());
        value.put("name", progress.getSubject().getName());
        value.put("colorHex", progress.getSubject().getColorHex());
        value.put("totalTasks", progress.getTotalTasks());
        value.put("completedTasks", progress.getCompletedTasks());
        value.put("openTasks", progress.getOpenTasks());
        value.put("completionPercent", progress.getCompletionPercent());
        value.put("hoursLast7Days", progress.getHoursLast7Days());
        return value;
    }

    private static Map<String, Object> blockMap(ScheduledBlock block) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("start", block.getStart().toString());
        value.put("end", block.getEnd().toString());
        value.put("durationMinutes", block.getDurationMinutes());
        value.put("subject", subjectMap(block.getSubject()));
        value.put("task", taskMap(block.getTask()));
        value.put("reason", block.getReason());
        return value;
    }

    private static Map<String, Object> recommendationMap(Recommendation recommendation) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("subject", subjectMap(recommendation.getSubject()));
        value.put("task", taskMap(recommendation.getTask()));
        value.put("score", recommendation.getScore());
        value.put("suggestedMinutes", recommendation.getSuggestedMinutes());
        value.put("explanations", recommendation.getExplanations());
        return value;
    }

    private static Priority priority(Map<String, Object> body) throws ValidationException {
        try {
            return Priority.fromString(string(body, "priority"));
        } catch (IllegalArgumentException e) {
            throw new ValidationException(e.getMessage());
        }
    }

    private static TaskStatus status(Map<String, Object> body) throws ValidationException {
        try {
            return TaskStatus.fromString(string(body, "status"));
        } catch (IllegalArgumentException e) {
            throw new ValidationException(e.getMessage());
        }
    }

    private static LocalDate date(Map<String, Object> body, String key) {
        try {
            return LocalDate.parse(string(body, key));
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Field \"" + key + "\" must use YYYY-MM-DD format.");
        }
    }

    private static String pathId(String path, String prefix) {
        String encoded = path.substring(prefix.length());
        if (encoded.isBlank() || encoded.contains("/")) {
            throw new IllegalArgumentException("A valid record ID is required.");
        }
        return URLDecoder.decode(encoded, StandardCharsets.UTF_8);
    }

    private static String string(Map<String, Object> body, String key) {
        Object value = body.get(key);
        if (!(value instanceof String text)) {
            throw new IllegalArgumentException("Field \"" + key + "\" must be a string.");
        }
        return text;
    }

    private static String optionalString(Map<String, Object> body, String key) {
        Object value = body.get(key);
        if (value == null) {
            return "";
        }
        if (!(value instanceof String text)) {
            throw new IllegalArgumentException("Field \"" + key + "\" must be a string.");
        }
        return text;
    }

    private static double decimal(Map<String, Object> body, String key) {
        Object value = body.get(key);
        if (!(value instanceof Number number)) {
            throw new IllegalArgumentException("Field \"" + key + "\" must be a number.");
        }
        return number.doubleValue();
    }

    private static int integer(Map<String, Object> body, String key) {
        Object value = body.get(key);
        if (!(value instanceof Number number) || number.doubleValue() != number.intValue()) {
            throw new IllegalArgumentException("Field \"" + key + "\" must be a whole number.");
        }
        return number.intValue();
    }

    private static Map<String, Object> error(String message) {
        return Map.of("error", message == null || message.isBlank() ? "The request could not be completed." : message);
    }

    private static String mimeType(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (name.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (name.endsWith(".js")) {
            return "text/javascript; charset=utf-8";
        }
        if (name.endsWith(".svg")) {
            return "image/svg+xml";
        }
        if (name.endsWith(".png")) {
            return "image/png";
        }
        return "application/octet-stream";
    }

    private static void methodNotAllowed(HttpExchange exchange, String allowed) throws IOException {
        exchange.getResponseHeaders().set("Allow", allowed);
        sendJson(exchange, 405, error("Method not allowed."));
    }

    private static void sendJson(HttpExchange exchange, int status, Object value) throws IOException {
        byte[] body = Json.stringify(value).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(status, body.length);
        exchange.getResponseBody().write(body);
    }

    private static void setSecurityHeaders(Headers headers) {
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("X-Frame-Options", "DENY");
        headers.set("Referrer-Policy", "no-referrer");
        headers.set("Content-Security-Policy",
                "default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; "
                        + "connect-src 'self'; base-uri 'none'; form-action 'self'; frame-ancestors 'none'");
    }
}
