package smartstudyplanner.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;

/**
 * Compact metric card: tinted icon tile and label on top, large value, and a short caption.
 */
public class StatCard extends RoundedPanel {
    private final JLabel valueLabel;
    private final JLabel captionLabel;

    public StatCard(String title, String value, String caption, IconFactory.Glyph glyph, Color accent) {
        super(18, UITheme.surface(), UITheme.border(), true);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));

        JPanel top = UIHelper.transparent(new BorderLayout(9, 0));
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));

        RoundedPanel tile = new RoundedPanel(11, UIHelper.softTint(accent));
        tile.setLayout(new BorderLayout());
        tile.setPreferredSize(new Dimension(34, 34));
        tile.setMaximumSize(new Dimension(34, 34));
        tile.add(new JLabel(IconFactory.icon(glyph, 17, accent)), BorderLayout.CENTER);

        JPanel tileHolder = UIHelper.transparent(new BorderLayout());
        tileHolder.add(tile, BorderLayout.CENTER);
        tileHolder.setMaximumSize(new Dimension(34, 34));
        top.add(tileHolder, BorderLayout.WEST);

        JLabel titleLabel = UIHelper.label(title, UITheme.font(Font.BOLD, 11.5f), UITheme.textMuted());
        top.add(titleLabel, BorderLayout.CENTER);
        add(top);
        add(Box.createVerticalStrut(9));

        valueLabel = UIHelper.label(value, UITheme.font(Font.BOLD, 24f), UITheme.text());
        valueLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(valueLabel);
        add(Box.createVerticalStrut(1));

        captionLabel = UIHelper.label(caption == null ? "" : caption, UITheme.font(Font.PLAIN, 11f), UITheme.textMuted());
        captionLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(captionLabel);
    }

    public void setValue(String value) {
        valueLabel.setText(value);
    }

    public void setCaption(String caption) {
        captionLabel.setText(caption == null ? "" : caption);
    }
}
