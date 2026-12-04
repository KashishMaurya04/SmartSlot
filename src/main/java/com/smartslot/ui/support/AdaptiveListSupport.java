package com.smartslot.ui.support;

import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.ListModel;
import javax.swing.SwingUtilities;
import javax.swing.event.ListDataEvent;
import javax.swing.event.ListDataListener;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.Objects;

/** Content-adaptive viewport sizing for short diagnosis/repair lists. */
public final class AdaptiveListSupport {

    public static final int DEFAULT_MAX_VISIBLE = 8;
    private static final int EMPTY_BODY = 28;
    private static final int ROW_PAD = 4;

    private AdaptiveListSupport() {
    }

    public static void apply(JList<?> list, JScrollPane scroll) {
        apply(list, scroll, DEFAULT_MAX_VISIBLE);
    }

    public static void apply(JList<?> list, JScrollPane scroll, int maxVisible) {
        Objects.requireNonNull(list, "list");
        Objects.requireNonNull(scroll, "scroll");
        int cap = Math.max(2, maxVisible);
        Runnable refresh = () -> refreshViewport(list, scroll, cap);
        list.getModel().addListDataListener(new ListDataListener() {
            @Override
            public void intervalAdded(ListDataEvent e) {
                SwingUtilities.invokeLater(refresh);
            }

            @Override
            public void intervalRemoved(ListDataEvent e) {
                SwingUtilities.invokeLater(refresh);
            }

            @Override
            public void contentsChanged(ListDataEvent e) {
                SwingUtilities.invokeLater(refresh);
            }
        });
        scroll.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                refresh.run();
            }
        });
        refresh.run();
    }

    public static void refreshViewport(JList<?> list, JScrollPane scroll, int maxVisible) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> refreshViewport(list, scroll, maxVisible));
            return;
        }
        ListModel<?> model = list.getModel();
        int rows = model.getSize();
        int rowHeight = Math.max(18, list.getFixedCellHeight() > 0
                ? list.getFixedCellHeight()
                : list.getFontMetrics(list.getFont()).getHeight() + ROW_PAD);
        int body = rows <= 0 ? EMPTY_BODY : Math.min(rows, maxVisible) * rowHeight;
        Insets insets = scroll.getInsets();
        int border = 0;
        if (scroll.getBorder() != null) {
            Insets bi = scroll.getBorder().getBorderInsets(scroll);
            border = bi.top + bi.bottom;
        }
        int height = body + insets.top + insets.bottom + border + 8;
        scroll.setMinimumSize(new Dimension(120, Math.min(height, EMPTY_BODY + border + 8)));
        scroll.setPreferredSize(new Dimension(10, height));
        scroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, height));
        scroll.revalidate();
        Component parent = scroll.getParent();
        if (parent != null) {
            parent.revalidate();
        }
    }
}
