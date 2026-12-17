package smartstudyplanner.ui;

import smartstudyplanner.model.AppNotification;
import smartstudyplanner.model.Student;
import smartstudyplanner.model.ThemeMode;
import smartstudyplanner.service.PlannerContext;
import smartstudyplanner.ui.dialogs.ProfileDialog;
import smartstudyplanner.util.DateTimeUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Main application window: fixed dark sidebar, page header, card-based content area and toast layer.
 * The whole interface is rebuilt from the current theme whenever the user switches appearance.
 */
public class DashboardFrame extends JFrame {
    public static final String PAGE_DASHBOARD = "dashboard";
    public static final String PAGE_SUBJECTS = "subjects";
    public static final String PAGE_TASKS = "tasks";
    public static final String PAGE_SCHEDULER = "scheduler";
    public static final String PAGE_SESSION = "session";
    public static final String PAGE_PROGRESS = "progress";

    private static final String[][] PAGES = {
            {PAGE_DASHBOARD, "Dashboard", "Your study snapshot for today", "DASHBOARD"},
            {PAGE_SUBJECTS, "Subjects", "Manage the courses you are studying this term", "BOOK"},
            {PAGE_TASKS, "Tasks & Assignments", "Capture deadlines, track status and stay ahead", "TASKS"},
            {PAGE_SCHEDULER, "Smart Study Scheduler", "Explainable, priority-aware recommendations for your next session", "SPARKLES"},
            {PAGE_SESSION, "Study Session", "Start a focused timer and log real study time", "TIMER"},
            {PAGE_PROGRESS, "Progress & Insights", "Trends, subject balance and your productivity score", "CHART"}
    };

    private enum ToastKind { SUCCESS, INFO, ERROR }

    private final PlannerContext context;
    private final CardLayout cardLayout = new CardLayout();
    private final Map<String, AppPanel> panels = new LinkedHashMap<>();
    private final Map<String, SidebarButton> navButtons = new LinkedHashMap<>();

    private JPanel cardsPanel;
    private JLabel pageTitleLabel;
    private JLabel pageSubtitleLabel;
    private JLabel dateLabel;
    private JLabel profileNameLabel;
    private JLabel profileGoalLabel;
    private JLabel avatarLabel;
    private RoundIconButton bellButton;
    private ModernButton themeButton;
    private javax.swing.JComponent toastComponent;
    private Timer toastTimer;
    private ComponentAdapter toastResizeListener;
    private String currentKey = PAGE_DASHBOARD;

    public DashboardFrame(PlannerContext context) {
        super("Smart Study Planner");
        this.context = context;
        Student student = context.getStudentService().getStudent();
        UITheme.setDark(student.getTheme() == ThemeMode.DARK);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImage(buildAppIcon());

        Toolkit toolkit = Toolkit.getDefaultToolkit();
        Dimension screen = toolkit.getScreenSize();
        int width = Math.max(1060, Math.min(1420, (int) (screen.width * 0.9)));
        int height = Math.max(700, Math.min(920, (int) (screen.height * 0.88)));
        setSize(width, height);
        setMinimumSize(new Dimension(1060, 700));
        setLocationRelativeTo(null);

        rebuildUi(PAGE_DASHBOARD);
    }

    // ------------------------------------------------------------------ navigation

    public void navigateTo(String key) {
        if (!panels.containsKey(key)) {
            return;
        }
        currentKey = key;
        cardLayout.show(cardsPanel, key);
        for (Map.Entry<String, SidebarButton> entry : navButtons.entrySet()) {
            entry.getValue().setActive(entry.getKey().equals(key));
        }
        pageTitleLabel.setText(meta(key, 1));
        pageSubtitleLabel.setText(meta(key, 2));
        panels.get(key).onShow();
    }

    /**
     * Opens the session page prefilled with a subject and planned duration. Passing a null subject
     * simply opens the setup form with the given duration (or the last choice when minutes <= 0).
     */
    public void openFocusSession(String subjectId, int plannedMinutes) {
        navigateTo(PAGE_SESSION);
        AppPanel panel = panels.get(PAGE_SESSION);
        if (panel instanceof StudySessionPanel sessionPanel) {
            sessionPanel.prepareSession(subjectId, plannedMinutes);
        }
    }

    /**
     * Called by child panels after they change persisted data. Chrome (profile, bell, theme) is
     * refreshed; other pages reload themselves whenever they are shown.
     */
    public void notifyDataChanged() {
        refreshChrome();
    }

    public void openProfileDialog() {
        if (StudySessionPanel.isSessionActive()) {
            showInfo("Finish or stop the active study session before changing your profile.");
            return;
        }
        ProfileDialog.Result result = ProfileDialog.open(this, context);
        if (result == ProfileDialog.Result.SAVED) {
            refreshChrome();
            AppPanel current = panels.get(currentKey);
            if (current != null) {
                current.refreshData();
            }
            showSuccess("Profile updated.");
        } else if (result == ProfileDialog.Result.RESET) {
            Student student = context.getStudentService().getStudent();
            UITheme.setDark(student.getTheme() == ThemeMode.DARK);
            rebuildUi(currentKey);
            showSuccess("Fresh demo data restored.");
        }
    }

    // ------------------------------------------------------------------ toast messages

    public void showSuccess(String message) {
        showToast(message, ToastKind.SUCCESS);
    }

    public void showInfo(String message) {
        showToast(message, ToastKind.INFO);
    }

    public void showError(String message) {
        showToast(message, ToastKind.ERROR);
    }

    private void showToast(String message, ToastKind kind) {
        hideToast();
        Color accent;
        IconFactory.Glyph glyph;
        switch (kind) {
            case SUCCESS -> {
                accent = UITheme.success();
                glyph = IconFactory.Glyph.CHECK;
            }
            case ERROR -> {
                accent = UITheme.danger();
                glyph = IconFactory.Glyph.ALERT;
            }
            default -> {
                accent = UITheme.info();
                glyph = IconFactory.Glyph.INFO;
            }
        }

        RoundedPanel toast = new RoundedPanel(14, UITheme.surface(), UITheme.border(), true);
        toast.setLayout(new BoxLayout(toast, BoxLayout.X_AXIS));
        toast.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 18));
        RoundedPanel tile = new RoundedPanel(10, UIHelper.softTint(accent));
        tile.setLayout(new BorderLayout());
        tile.setBorder(BorderFactory.createEmptyBorder(6, 6, 6, 6));
        tile.add(new JLabel(IconFactory.icon(glyph, 15, accent)), BorderLayout.CENTER);
        tile.setPreferredSize(new Dimension(28, 28));
        tile.setMaximumSize(new Dimension(28, 28));
        tile.setMinimumSize(new Dimension(28, 28));
        toast.add(tile);
        toast.add(Box.createHorizontalStrut(10));
        String safe = UIHelper.escapeHtml(message);
        JLabel text = UIHelper.label("<html><div style='width:380px;'>" + safe + "</div></html>",
                UITheme.font(Font.BOLD, 12.5f), UITheme.text());
        toast.add(text);

        Dimension preferred = toast.getPreferredSize();
        toast.setSize(preferred.width, preferred.height);
        JLayeredPane layered = getLayeredPane();
        layered.add(toast, JLayeredPane.POPUP_LAYER);
        toastComponent = toast;

        toastResizeListener = new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                positionToast();
            }
        };
        addComponentListener(toastResizeListener);

        positionToast();
        layered.revalidate();
        layered.repaint();

        toastTimer = new Timer(3200, e -> hideToast());
        toastTimer.setRepeats(false);
        toastTimer.start();
    }

    private void positionToast() {
        if (toastComponent == null) {
            return;
        }
        JLayeredPane layered = getLayeredPane();
        int x = Math.max(12, (layered.getWidth() - toastComponent.getWidth()) / 2);
        int y = Math.max(12, layered.getHeight() - toastComponent.getHeight() - 38);
        toastComponent.setLocation(x, y);
    }

    private void hideToast() {
        if (toastTimer != null) {
            toastTimer.stop();
            toastTimer = null;
        }
        if (toastResizeListener != null) {
            removeComponentListener(toastResizeListener);
            toastResizeListener = null;
        }
        if (toastComponent != null) {
            JLayeredPane layered = getLayeredPane();
            layered.remove(toastComponent);
            toastComponent = null;
            layered.revalidate();
            layered.repaint();
        }
    }

    // ------------------------------------------------------------------ UI construction

    private void rebuildUi(String key) {
        hideToast();
        navButtons.clear();
        panels.clear();

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(UITheme.bg());
        root.add(buildSidebar(), BorderLayout.WEST);

        JPanel main = new JPanel(new BorderLayout());
        main.setOpaque(false);
        main.add(buildTopBar(), BorderLayout.NORTH);

        cardsPanel = new JPanel(cardLayout);
        cardsPanel.setOpaque(false);
        panels.put(PAGE_DASHBOARD, new DashboardPanel(context, this));
        panels.put(PAGE_SUBJECTS, new SubjectPanel(context, this));
        panels.put(PAGE_TASKS, new TaskPanel(context, this));
        panels.put(PAGE_SCHEDULER, new SchedulerPanel(context, this));
        panels.put(PAGE_SESSION, new StudySessionPanel(context, this));
        panels.put(PAGE_PROGRESS, new ProgressPanel(context, this));
        for (Map.Entry<String, AppPanel> entry : panels.entrySet()) {
            cardsPanel.add(entry.getValue(), entry.getKey());
        }
        main.add(cardsPanel, BorderLayout.CENTER);
        root.add(main, BorderLayout.CENTER);

        setContentPane(root);
        revalidate();
        repaint();

        String target = panels.containsKey(key) ? key : PAGE_DASHBOARD;
        currentKey = target;
        cardLayout.show(cardsPanel, target);
        pageTitleLabel.setText(meta(target, 1));
        pageSubtitleLabel.setText(meta(target, 2));
        refreshChrome();
        for (Map.Entry<String, SidebarButton> entry : navButtons.entrySet()) {
            entry.getValue().setActive(entry.getKey().equals(target));
        }
        panels.get(target).onShow();
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(UITheme.sidebarBg());
        sidebar.setPreferredSize(new Dimension(248, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(22, 16, 18, 16));

        // Brand
        JPanel brand = UIHelper.transparent(new BorderLayout(11, 0));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        GradientPanel logo = new GradientPanel(UITheme.primary(), UITheme.accent(), 14);
        logo.setLayout(new BorderLayout());
        logo.setPreferredSize(new Dimension(44, 44));
        logo.setMaximumSize(new Dimension(44, 44));
        JLabel cap = new JLabel(IconFactory.icon(IconFactory.Glyph.GRADUATION, 24, Color.WHITE), SwingConstants.CENTER);
        logo.add(cap, BorderLayout.CENTER);
        brand.add(logo, BorderLayout.WEST);

        JPanel brandText = UIHelper.verticalPanel();
        brandText.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
        JLabel name = UIHelper.label("Smart Study", UITheme.font(Font.BOLD, 16f), Color.WHITE);
        JLabel sub = UIHelper.label("P L A N N E R", UITheme.font(Font.BOLD, 9.5f), UITheme.sidebarMuted());
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);
        brandText.add(name);
        brandText.add(Box.createVerticalStrut(3));
        brandText.add(sub);
        brand.add(brandText, BorderLayout.CENTER);
        sidebar.add(brand);
        sidebar.add(Box.createVerticalStrut(28));

        sidebar.add(sectionLabel("WORKSPACE"));
        sidebar.add(Box.createVerticalStrut(8));

        addNav(sidebar, PAGE_DASHBOARD, "Dashboard", IconFactory.Glyph.DASHBOARD);
        addNav(sidebar, PAGE_SUBJECTS, "Subjects", IconFactory.Glyph.BOOK);
        addNav(sidebar, PAGE_TASKS, "Tasks", IconFactory.Glyph.TASKS);
        addNav(sidebar, PAGE_SCHEDULER, "Smart Scheduler", IconFactory.Glyph.SPARKLES);
        addNav(sidebar, PAGE_SESSION, "Study Session", IconFactory.Glyph.TIMER);
        addNav(sidebar, PAGE_PROGRESS, "Progress", IconFactory.Glyph.CHART);

        sidebar.add(Box.createVerticalGlue());

        Student student = context.getStudentService().getStudent();
        boolean dark = UITheme.isDark();
        themeButton = new ModernButton(dark ? "Light mode" : "Dark mode", ModernButton.Style.SECONDARY,
                IconFactory.icon(dark ? IconFactory.Glyph.SUN : IconFactory.Glyph.MOON, 16, UITheme.textMuted()));
        themeButton.setToolTipText("Switch between light and dark appearance");
        themeButton.setHorizontalAlignment(SwingConstants.LEFT);
        themeButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        themeButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        themeButton.setPreferredSize(new Dimension(210, 40));
        themeButton.addActionListener(e -> toggleTheme());
        sidebar.add(themeButton);
        sidebar.add(Box.createVerticalStrut(12));

        // Profile card
        RoundedPanel profile = new RoundedPanel(16, UITheme.sidebarCard(), null);
        profile.setLayout(new BorderLayout(9, 0));
        profile.setBorder(BorderFactory.createEmptyBorder(11, 11, 11, 8));
        profile.setAlignmentX(Component.LEFT_ALIGNMENT);
        profile.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
        profile.setPreferredSize(new Dimension(216, 64));
        profile.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        profile.setToolTipText("Edit study profile");

        GradientPanel avatar = new GradientPanel(UITheme.primary(), UITheme.accent(), 13);
        avatar.setLayout(new BorderLayout());
        avatar.setPreferredSize(new Dimension(42, 42));
        avatarLabel = UIHelper.label(student.getInitials(), UITheme.font(Font.BOLD, 14f), Color.WHITE);
        avatarLabel.setHorizontalAlignment(SwingConstants.CENTER);
        avatar.add(avatarLabel, BorderLayout.CENTER);
        profile.add(avatar, BorderLayout.WEST);

        JPanel who = UIHelper.verticalPanel();
        who.setBorder(BorderFactory.createEmptyBorder(2, 0, 0, 0));
        profileNameLabel = UIHelper.label(student.getName(), UITheme.font(Font.BOLD, 13f), Color.WHITE);
        profileGoalLabel = UIHelper.label("Goal " + DateTimeUtil.formatHours(student.getDailyGoalHours()) + " / day",
                UITheme.font(Font.PLAIN, 11f), UITheme.sidebarMuted());
        profileNameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        profileGoalLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        who.add(profileNameLabel);
        who.add(Box.createVerticalStrut(4));
        who.add(profileGoalLabel);
        profile.add(who, BorderLayout.CENTER);

        RoundIconButton edit = new RoundIconButton(
                IconFactory.icon(IconFactory.Glyph.EDIT, 15, UITheme.sidebarText()), 28, "Edit profile");
        edit.addActionListener(e -> openProfileDialog());
        JPanel editHolder = UIHelper.transparent(new BorderLayout());
        editHolder.add(edit, BorderLayout.CENTER);
        profile.add(editHolder, BorderLayout.EAST);

        MouseAdapter profileClick = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                openProfileDialog();
            }
        };
        profile.addMouseListener(profileClick);
        avatar.addMouseListener(profileClick);
        who.addMouseListener(profileClick);
        profileNameLabel.addMouseListener(profileClick);
        profileGoalLabel.addMouseListener(profileClick);

        sidebar.add(profile);
        sidebar.add(Box.createVerticalStrut(12));

        JLabel footer = UIHelper.label("Offline \u2022 CSV storage", UITheme.font(Font.PLAIN, 10.5f), UITheme.sidebarMuted());
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        footer.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        sidebar.add(footer);
        return sidebar;
    }

    private JLabel sectionLabel(String text) {
        JLabel label = UIHelper.label(text, UITheme.font(Font.BOLD, 10f), UITheme.sidebarMuted());
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        return label;
    }

    private void addNav(JPanel sidebar, String key, String text, IconFactory.Glyph glyph) {
        SidebarButton button = new SidebarButton(text, glyph);
        button.addActionListener(e -> navigateTo(key));
        navButtons.put(key, button);
        sidebar.add(button);
        sidebar.add(Box.createVerticalStrut(4));
    }

    private JPanel buildTopBar() {
        JPanel top = UIHelper.transparent(new BorderLayout());
        top.setBorder(BorderFactory.createEmptyBorder(20, 28, 12, 28));

        JPanel titles = UIHelper.verticalPanel();
        pageTitleLabel = UIHelper.label("Dashboard", UITheme.font(Font.BOLD, 24f), UITheme.text());
        pageSubtitleLabel = UIHelper.label("", UITheme.font(Font.PLAIN, 12.5f), UITheme.textMuted());
        titles.add(pageTitleLabel);
        titles.add(Box.createVerticalStrut(4));
        titles.add(pageSubtitleLabel);
        top.add(titles, BorderLayout.WEST);

        JPanel actions = UIHelper.transparent(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 10, 0));
        actions.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));

        RoundedPanel datePill = new RoundedPanel(14, UITheme.surface(), UITheme.border());
        datePill.setLayout(new BoxLayout(datePill, BoxLayout.X_AXIS));
        datePill.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 14));
        datePill.add(new JLabel(IconFactory.icon(IconFactory.Glyph.CALENDAR, 15, UITheme.primary())));
        datePill.add(Box.createHorizontalStrut(8));
        dateLabel = UIHelper.label("", UITheme.font(Font.BOLD, 12f), UITheme.text());
        datePill.add(dateLabel);
        actions.add(datePill);

        bellButton = new RoundIconButton(IconFactory.icon(IconFactory.Glyph.BELL, 19, UITheme.textMuted()), 40, "Notifications");
        bellButton.addActionListener(e -> openNotifications());
        actions.add(bellButton);
        top.add(actions, BorderLayout.EAST);
        return top;
    }

    private void openNotifications() {
        List<AppNotification> live = liveNotifications();
        NotificationsPopup.show(bellButton, live);
    }

    private List<AppNotification> liveNotifications() {
        Student student = context.getStudentService().getStudent();
        return context.getNotificationManager().buildNotifications(student,
                context.getSubjectService().getAll(), context.getTaskService().getAll(),
                context.getSessionService().getAll(), LocalDateTime.now());
    }

    private void refreshChrome() {
        Student student = context.getStudentService().getStudent();
        if (dateLabel != null) {
            LocalDate today = LocalDate.now();
            dateLabel.setText(DateTimeUtil.formatLongDate(today));
        }
        if (profileNameLabel != null) {
            profileNameLabel.setText(ellipsize(student.getName(), 15));
            profileNameLabel.setToolTipText(student.getName());
            profileGoalLabel.setText("Goal " + DateTimeUtil.formatHours(student.getDailyGoalHours()) + " / day");
            avatarLabel.setText(student.getInitials());
            if (themeButton != null) {
                boolean dark = UITheme.isDark();
                themeButton.setText(dark ? "Light mode" : "Dark mode");
                Icon icon = IconFactory.icon(dark ? IconFactory.Glyph.SUN : IconFactory.Glyph.MOON, 16, UITheme.textMuted());
                themeButton.setIcon(icon);
            }
        }
        if (bellButton != null) {
            List<AppNotification> notifications = liveNotifications();
            bellButton.setBadgeCount(notifications.size());
            bellButton.setToolTipText(notifications.isEmpty() ? "Notifications \u2014 nothing needs attention"
                    : notifications.size() + (notifications.size() == 1 ? " notification" : " notifications"));
        }
        if (cardsPanel != null) {
            revalidate();
            repaint();
        }
    }

    private void toggleTheme() {
        if (StudySessionPanel.isSessionActive()) {
            showInfo("Finish or stop the active study session before switching themes.");
            return;
        }
        try {
            Student student = context.getStudentService().getStudent();
            ThemeMode next = student.getTheme() == ThemeMode.DARK ? ThemeMode.LIGHT : ThemeMode.DARK;
            context.getStudentService().updateTheme(next);
            UITheme.setDark(next == ThemeMode.DARK);
            rebuildUi(currentKey);
            showSuccess(next == ThemeMode.DARK ? "Dark theme enabled." : "Light theme enabled.");
        } catch (Exception e) {
            showError("Could not switch theme. " + e.getMessage());
        }
    }

    private String meta(String key, int index) {
        for (String[] row : PAGES) {
            if (row[0].equals(key)) {
                return row[index];
            }
        }
        return index == 1 ? "Smart Study Planner" : "";
    }

    private static String ellipsize(String text, int max) {
        if (text == null) {
            return "";
        }
        if (text.length() <= max) {
            return text;
        }
        return text.substring(0, Math.max(1, max - 1)).trim() + "\u2026";
    }

    private static BufferedImage buildAppIcon() {
        BufferedImage image = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setPaint(new GradientPaint(0, 0, new Color(0x6366F1), 64, 64, new Color(0x8B5CF6)));
        g2.fillRoundRect(2, 2, 60, 60, 16, 16);
        Icon cap = IconFactory.icon(IconFactory.Glyph.GRADUATION, 38, Color.WHITE);
        cap.paintIcon(null, g2, 13, 13);
        g2.dispose();
        return image;
    }
}
