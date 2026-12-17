package smartstudyplanner.ui;

import smartstudyplanner.model.AppNotification;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.List;

/**
 * Builds and shows the notification center popup anchored to the bell button.
 */
public final class NotificationsPopup {
    private static final int WIDTH = 404;

    private NotificationsPopup() {
    }

    public static void show(Component anchor, List<AppNotification> notifications) {
        List<AppNotification> items = notifications == null ? List.of() : notifications;

        JPopupMenu popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        popup.setBackground(UITheme.surface());

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setOpaque(false);
        content.setPreferredSize(new Dimension(WIDTH, Math.min(540, 84 + Math.min(items.size(), 5) * 86)));

        JPanel header = UIHelper.transparent(new BorderLayout());
        header.setBorder(BorderFactory.createEmptyBorder(2, 6, 0, 6));
        header.add(UIHelper.label("Notifications", UITheme.font(Font.BOLD, 16f), UITheme.text()), BorderLayout.WEST);
        Badge countBadge = new Badge(String.valueOf(items.size()), UITheme.primary());
        header.add(countBadge, BorderLayout.EAST);
        content.add(header, BorderLayout.NORTH);

        if (items.isEmpty()) {
            JPanel empty = UIHelper.emptyState(IconFactory.Glyph.CHECK, "You're all caught up",
                    "Deadline reminders, goal updates and your next study block will appear here.", UITheme.success());
            empty.setPreferredSize(new Dimension(WIDTH - 16, 170));
            content.add(empty, BorderLayout.CENTER);
        } else {
            JPanel list = UIHelper.verticalPanel();
            list.setBorder(BorderFactory.createEmptyBorder(2, 0, 4, 2));
            for (int i = 0; i < items.size(); i++) {
                list.add(buildRow(items.get(i)));
                if (i < items.size() - 1) {
                    list.add(Box.createVerticalStrut(7));
                }
            }
            JScrollPane scroll = new JScrollPane(list);
            scroll.setBorder(null);
            scroll.setOpaque(false);
            scroll.getViewport().setOpaque(false);
            scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
            scroll.getVerticalScrollBar().setUnitIncrement(16);
            scroll.setPreferredSize(new Dimension(WIDTH - 8, Math.min(430, Math.max(150, items.size() * 86))));
            content.add(scroll, BorderLayout.CENTER);
        }
        popup.add(content);
        int width = popup.getPreferredSize().width;
        popup.show(anchor, anchor.getWidth() - width, anchor.getHeight() + 8);
    }

    private static JPanel buildRow(AppNotification notification) {
        Color accent;
        IconFactory.Glyph glyph;
        switch (notification.getLevel()) {
            case DANGER -> {
                accent = UITheme.danger();
                glyph = IconFactory.Glyph.ALERT;
            }
            case WARNING -> {
                accent = UITheme.warning();
                glyph = IconFactory.Glyph.CLOCK;
            }
            case SUCCESS -> {
                accent = UITheme.success();
                glyph = IconFactory.Glyph.CHECK;
            }
            default -> {
                accent = UITheme.info();
                glyph = IconFactory.Glyph.INFO;
            }
        }

        RoundedPanel row = new RoundedPanel(14, UITheme.surfaceAlt());
        row.setLayout(new BorderLayout(10, 0));
        row.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 12));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedPanel tile = new RoundedPanel(11, UIHelper.softTint(accent));
        tile.setLayout(new BorderLayout());
        tile.setPreferredSize(new Dimension(36, 36));
        tile.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        tile.add(new JLabel(IconFactory.icon(glyph, 18, accent)), BorderLayout.CENTER);

        JPanel text = UIHelper.verticalPanel();
        JLabel title = UIHelper.label("<html><div style='width:270px;'>" + UIHelper.escapeHtml(notification.getTitle())
                + "</div></html>", UITheme.font(Font.BOLD, 12.5f), UITheme.text());
        JLabel message = UIHelper.label("<html><div style='width:270px;'>"
                + UIHelper.escapeHtml(notification.getMessage()) + "</div></html>",
                UITheme.font(Font.PLAIN, 11.5f), UITheme.textMuted());
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        message.setAlignmentX(Component.LEFT_ALIGNMENT);
        text.add(title);
        text.add(Box.createVerticalStrut(3));
        text.add(message);

        JPanel center = UIHelper.transparent(new BorderLayout());
        center.add(text, BorderLayout.CENTER);

        row.add(tile, BorderLayout.WEST);
        row.add(center, BorderLayout.CENTER);
        int height = Math.max(66, row.getPreferredSize().height);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        row.setPreferredSize(new Dimension(WIDTH - 28, height));
        return row;
    }
}
