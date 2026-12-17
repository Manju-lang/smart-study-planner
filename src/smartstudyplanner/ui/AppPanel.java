package smartstudyplanner.ui;

import smartstudyplanner.service.PlannerContext;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Window;

/**
 * Base class for the six main content panels. Panels live in a CardLayout and refresh whenever shown.
 */
public abstract class AppPanel extends JPanel {
    protected final PlannerContext context;
    protected final DashboardFrame frame;

    protected AppPanel(PlannerContext context, DashboardFrame frame) {
        super(new BorderLayout());
        this.context = context;
        this.frame = frame;
        setOpaque(false);
    }

    /**
     * Called by the frame whenever this panel becomes visible.
     */
    public void onShow() {
        refreshData();
    }

    /**
     * Rebuilds or updates the panel from current planner data.
     */
    public abstract void refreshData();

    protected Window window() {
        return SwingUtilities.getWindowAncestor(this);
    }
}
