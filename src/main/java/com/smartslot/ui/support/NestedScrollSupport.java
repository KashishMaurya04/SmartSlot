package com.smartslot.ui.support;

import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Point;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;
import java.util.Objects;

/**
 * When a nested {@link JScrollPane} cannot scroll further (or has no vertical bar),
 * forwards the wheel event to an ancestor scroll pane once — no recursive re-entry.
 */
public final class NestedScrollSupport {

    private NestedScrollSupport() {
    }

    public static void installBoundaryPassthrough(JScrollPane nested) {
        Objects.requireNonNull(nested, "nested");
        nested.addMouseWheelListener(new BoundaryPassthrough(nested));
        nested.getVerticalScrollBar().setUnitIncrement(16);
        nested.getVerticalScrollBar().setBlockIncrement(64);
        nested.getHorizontalScrollBar().setUnitIncrement(16);
    }

    public static void configurePrimary(JScrollPane scroll) {
        Objects.requireNonNull(scroll, "scroll");
        scroll.getVerticalScrollBar().setUnitIncrement(24);
        scroll.getVerticalScrollBar().setBlockIncrement(96);
        scroll.getHorizontalScrollBar().setUnitIncrement(16);
    }

    private static final class BoundaryPassthrough implements MouseWheelListener {
        private final JScrollPane owner;
        private boolean forwarding;

        private BoundaryPassthrough(JScrollPane owner) {
            this.owner = owner;
        }

        @Override
        public void mouseWheelMoved(MouseWheelEvent e) {
            if (forwarding || e.getWheelRotation() == 0) {
                return;
            }
            JScrollBar bar = owner.getVerticalScrollBar();
            boolean canScroll = bar.isVisible() && bar.getMaximum() > bar.getVisibleAmount();
            if (canScroll) {
                int value = bar.getValue();
                int extent = bar.getVisibleAmount();
                int max = bar.getMaximum();
                boolean scrollingDown = e.getWheelRotation() > 0;
                boolean atTop = value <= bar.getMinimum();
                boolean atBottom = value + extent >= max;
                if ((scrollingDown && !atBottom) || (!scrollingDown && !atTop)) {
                    return; // let nested pane consume
                }
            }
            JScrollPane ancestor = findAncestorScroll(owner, owner.getParent());
            if (ancestor == null) {
                return;
            }
            forwarding = true;
            try {
                Point p = SwingUtilities.convertPoint(owner, e.getPoint(), ancestor);
                MouseWheelEvent copy = new MouseWheelEvent(
                        ancestor,
                        e.getID(),
                        e.getWhen(),
                        e.getModifiersEx(),
                        p.x,
                        p.y,
                        e.getXOnScreen(),
                        e.getYOnScreen(),
                        e.getClickCount(),
                        e.isPopupTrigger(),
                        e.getScrollType(),
                        e.getScrollAmount(),
                        e.getWheelRotation(),
                        e.getPreciseWheelRotation());
                ancestor.dispatchEvent(copy);
                e.consume();
            } finally {
                forwarding = false;
            }
        }

        private static JScrollPane findAncestorScroll(JScrollPane nested, Component start) {
            for (Component c = start; c != null; c = c.getParent()) {
                if (c instanceof JScrollPane scroll && c != nested) {
                    return scroll;
                }
            }
            return null;
        }
    }
}
