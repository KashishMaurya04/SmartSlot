package com.smartslot.ui.support;

import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Insets;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.Objects;

/**
 * Content-adaptive height for wrapped {@link JTextArea} panels (e.g. Conflict Analysis).
 * Short text stays compact; long text grows then scrolls inside a viewport-aware cap.
 */
public final class AdaptiveTextSupport {

    private static final int MIN_HEIGHT = 72;
    private static final int CHROME_RESERVE = 160;
    private static final int ABSOLUTE_MAX_HEIGHT = 640;

    private AdaptiveTextSupport() {
    }

    public static void install(JTextArea area, JScrollPane scroll) {
        Objects.requireNonNull(area, "area");
        Objects.requireNonNull(scroll, "scroll");
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);

        Runnable refresh = () -> refresh(area, scroll);
        area.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { schedule(refresh); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { schedule(refresh); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { schedule(refresh); }
        });
        scroll.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                refresh.run();
            }
        });
        area.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                refresh.run();
            }
        });
        refresh.run();
    }

    public static void refresh(JTextArea area, JScrollPane scroll) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> refresh(area, scroll));
            return;
        }
        int width = scroll.getViewport() != null && scroll.getViewport().getWidth() > 40
                ? scroll.getViewport().getWidth()
                : Math.max(280, scroll.getWidth() - 16);
        if (width <= 40) {
            width = 480;
        }

        Insets margin = area.getInsets();
        int textWidth = Math.max(40, width - margin.left - margin.right);
        FontMetrics fm = area.getFontMetrics(area.getFont());
        int lineHeight = Math.max(1, fm.getHeight());
        int lines = countWrappedLines(area.getText(), fm, textWidth);
        int contentHeight = margin.top + margin.bottom + Math.max(1, lines) * lineHeight + 4;

        int maxHeight = resolveMaxHeight(scroll);
        int height = Math.min(Math.max(contentHeight, MIN_HEIGHT), maxHeight);

        Insets scrollInsets = scroll.getInsets();
        int border = 0;
        if (scroll.getBorder() != null) {
            Insets bi = scroll.getBorder().getBorderInsets(scroll);
            border = bi.top + bi.bottom;
        }
        scroll.setPreferredSize(new Dimension(10, height + scrollInsets.top + scrollInsets.bottom + border));
        scroll.revalidate();
        Component parent = scroll.getParent();
        if (parent != null) {
            parent.revalidate();
        }
    }

    static int countWrappedLines(String text, FontMetrics fm, int textWidth) {
        if (text == null || text.isEmpty()) {
            return 1;
        }
        int lines = 0;
        String[] paragraphs = text.split("\n", -1);
        for (String paragraph : paragraphs) {
            if (paragraph.isEmpty()) {
                lines++;
                continue;
            }
            int start = 0;
            int len = paragraph.length();
            while (start < len) {
                int end = findWrapEnd(paragraph, start, len, fm, textWidth);
                start = Math.max(start + 1, end);
                lines++;
            }
        }
        return Math.max(1, lines);
    }

    private static int findWrapEnd(String text, int start, int len, FontMetrics fm, int textWidth) {
        int low = start + 1;
        int high = len;
        int fit = start + 1;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            int width = fm.stringWidth(text.substring(start, mid));
            if (width <= textWidth) {
                fit = mid;
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        if (fit >= len) {
            return len;
        }
        int space = text.lastIndexOf(' ', fit - 1);
        if (space >= start) {
            return space + 1;
        }
        return fit;
    }

    private static int resolveMaxHeight(Component context) {
        for (Component c = context; c != null; c = c.getParent()) {
            if (c instanceof JScrollPane scroll
                    && Boolean.TRUE.equals(scroll.getClientProperty("smartslot.primaryWorkspaceScroll"))) {
                JViewport viewport = scroll.getViewport();
                int h = viewport == null ? 0 : viewport.getHeight();
                if (h > 0) {
                    return Math.min(ABSOLUTE_MAX_HEIGHT, Math.max(MIN_HEIGHT * 2, h - CHROME_RESERVE));
                }
            }
        }
        return ABSOLUTE_MAX_HEIGHT;
    }

    private static void schedule(Runnable refresh) {
        SwingUtilities.invokeLater(refresh);
    }
}
