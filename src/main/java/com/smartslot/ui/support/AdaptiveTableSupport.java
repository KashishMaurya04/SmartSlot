package com.smartslot.ui.support;

import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.event.TableModelEvent;
import javax.swing.event.TableModelListener;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.HierarchyEvent;
import java.util.Objects;
import java.util.function.IntSupplier;

/**
 * Content-adaptive {@link JTable} viewport sizing for management-style lists.
 * <p>
 * Height follows visible row count (header + rows + insets), capped by a viewport-aware
 * maximum so large datasets scroll inside the table while short lists stay compact.
 * Does not apply to availability matrices or timetable grids.
 */
public final class AdaptiveTableSupport {

    public static final int DEFAULT_ABSOLUTE_MAX_ROWS = 14;
    public static final int MIN_VISIBLE_ROWS_WHEN_EMPTY = 0;
    /** Compact empty body — must stay shorter than a single data row. */
    private static final int EMPTY_BODY_HEIGHT = 8;
    private static final int CHROME_RESERVE = 220;

    private AdaptiveTableSupport() {
    }

    /**
     * Preferred viewport height for the given visible row count and row metrics.
     */
    public static int preferredViewportHeight(JTable table, int visibleRows, int maxVisibleRows) {
        Objects.requireNonNull(table, "table");
        int header = table.getTableHeader() == null
                ? table.getRowHeight()
                : Math.max(table.getRowHeight(), table.getTableHeader().getPreferredSize().height);
        int rowHeight = Math.max(1, table.getRowHeight());
        int cappedMax = Math.max(1, maxVisibleRows);
        if (visibleRows <= 0) {
            return header + EMPTY_BODY_HEIGHT;
        }
        int shown = Math.min(visibleRows, cappedMax);
        return header + (shown * rowHeight);
    }

    public static Dimension preferredScrollableViewportSize(JTable table, int maxVisibleRows) {
        Objects.requireNonNull(table, "table");
        int rows = Math.max(0, table.getRowCount());
        int height = preferredViewportHeight(table, rows, maxVisibleRows);
        int width = Math.max(200, table.getPreferredSize().width);
        return new Dimension(width, height);
    }

    /**
     * Cap based on ancestor primary workspace viewport when available; never assumes a fixed screen size.
     */
    public static int maxVisibleRowsFor(Component context, JTable table, int absoluteMaxRows) {
        Objects.requireNonNull(table, "table");
        int absolute = Math.max(3, absoluteMaxRows);
        int rowHeight = Math.max(1, table.getRowHeight());
        int viewportHeight = resolveWorkspaceViewportHeight(context);
        if (viewportHeight <= 0) {
            return absolute;
        }
        int usable = Math.max(rowHeight * 3, viewportHeight - CHROME_RESERVE);
        int byViewport = Math.max(3, usable / rowHeight);
        return Math.min(absolute, byViewport);
    }

    public static void apply(JTable table, JScrollPane scroll) {
        apply(table, scroll, DEFAULT_ABSOLUTE_MAX_ROWS, () -> maxVisibleRowsFor(scroll, table, DEFAULT_ABSOLUTE_MAX_ROWS));
    }

    public static void apply(JTable table, JScrollPane scroll, int absoluteMaxRows, IntSupplier maxVisibleRows) {
        Objects.requireNonNull(table, "table");
        Objects.requireNonNull(scroll, "scroll");
        Objects.requireNonNull(maxVisibleRows, "maxVisibleRows");

        table.setFillsViewportHeight(false);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        Runnable refresh = () -> refreshViewport(table, scroll, maxVisibleRows.getAsInt());

        table.getModel().addTableModelListener(e -> {
            if (e.getType() == TableModelEvent.UPDATE && e.getFirstRow() == TableModelEvent.HEADER_ROW) {
                return;
            }
            SwingUtilities.invokeLater(refresh);
        });
        if (table.getRowSorter() != null) {
            table.getRowSorter().addRowSorterListener(e -> SwingUtilities.invokeLater(refresh));
        }
        scroll.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                refresh.run();
            }
        });
        table.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0 && table.isShowing()) {
                SwingUtilities.invokeLater(refresh);
            }
        });

        refresh.run();
    }

    public static void refreshViewport(JTable table, JScrollPane scroll, int maxVisibleRows) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> refreshViewport(table, scroll, maxVisibleRows));
            return;
        }
        Dimension viewport = preferredScrollableViewportSize(table, maxVisibleRows);
        table.setPreferredScrollableViewportSize(viewport);

        Insets insets = scroll.getInsets();
        int border = 0;
        if (scroll.getBorder() != null) {
            Insets bi = scroll.getBorder().getBorderInsets(scroll);
            border = bi.top + bi.bottom;
        }
        int height = viewport.height + insets.top + insets.bottom + border;
        scroll.setMinimumSize(new Dimension(160, Math.min(height, preferredViewportHeight(table, 1, maxVisibleRows) + border)));
        scroll.setPreferredSize(new Dimension(10, height));
        scroll.revalidate();
        Component parent = scroll.getParent();
        if (parent != null) {
            parent.revalidate();
        }
    }

    private static int resolveWorkspaceViewportHeight(Component context) {
        for (Component c = context; c != null; c = c.getParent()) {
            if (c instanceof JScrollPane scroll
                    && Boolean.TRUE.equals(scroll.getClientProperty("smartslot.primaryWorkspaceScroll"))) {
                JViewport viewport = scroll.getViewport();
                return viewport == null ? 0 : viewport.getHeight();
            }
        }
        for (Component c = context; c != null; c = c.getParent()) {
            if (c instanceof JViewport viewport && viewport.getHeight() > 0) {
                return viewport.getHeight();
            }
        }
        return 0;
    }
}
