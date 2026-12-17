package smartstudyplanner.ui;

import javax.swing.JPanel;
import java.awt.Component;
import java.awt.Dimension;

/**
 * Two vertical columns split at a fixed width ratio. Each column keeps its own preferred height and the
 * panel reports the height of the taller column, which fits naturally inside a vertical BoxLayout.
 */
public class TwoColumnPanel extends JPanel {
    private final double leftWeight;
    private final int gap;

    public TwoColumnPanel(double leftWeight, int gap, Component left, Component right) {
        super(null);
        this.leftWeight = leftWeight;
        this.gap = gap;
        setOpaque(false);
        setAlignmentX(Component.LEFT_ALIGNMENT);
        add(left);
        add(right);
    }

    @Override
    public void doLayout() {
        if (getComponentCount() < 2) {
            return;
        }
        int usable = Math.max(0, getWidth() - gap);
        int leftWidth = (int) Math.round(usable * leftWeight);
        Component left = getComponent(0);
        Component right = getComponent(1);
        int height = getHeight();
        left.setBounds(0, 0, leftWidth, height);
        right.setBounds(leftWidth + gap, 0, Math.max(0, usable - leftWidth), height);
    }

    @Override
    public Dimension getPreferredSize() {
        if (getComponentCount() < 2) {
            return super.getPreferredSize();
        }
        Dimension left = getComponent(0).getPreferredSize();
        Dimension right = getComponent(1).getPreferredSize();
        return new Dimension(left.width + gap + right.width, Math.max(left.height, right.height));
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }
}
