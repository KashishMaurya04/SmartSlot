package com.smartslot.ui.support;

import com.smartslot.ui.theme.UiTheme;

import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JToolTip;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableColumn;
import javax.swing.table.TableColumnModel;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.FontMetrics;
import java.util.Locale;
import java.util.Set;

/**
 * Content-aware report table presentation shared by all Reports module previews.
 */
public final class ReportTablePresentation {

    private static final int MIN_COL = 56;
    private static final int MAX_COL = 420;
    private static final int PAD = 18;
    private static final Set<String> NUMERIC_HINTS = Set.of(
            "period", "periods", "count", "capacity", "cap", "occupied", "eligible",
            "available", "utilization", "%", "score", "quality", "duration", "ms",
            "sessions", "conflicts", "remaining", "max weekly", "id");
    private static final Set<String> STATUS_HINTS = Set.of("status", "marker", "kind", "severity");

    private ReportTablePresentation() {
    }

    public static void apply(JTable table, JScrollPane scroll) {
        if (table == null || scroll == null) {
            return;
        }
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        table.setFillsViewportHeight(false);
        table.setRowHeight(Math.max(24, table.getRowHeight()));
        table.getTableHeader().setReorderingAllowed(false);
        table.setDefaultRenderer(Object.class, new ReportCellRenderer());
        resizeColumns(table, scroll);
        AdaptiveTableSupport.apply(table, scroll, 18,
                () -> AdaptiveTableSupport.maxVisibleRowsFor(scroll, table, 18));
        scroll.addComponentListener(new java.awt.event.ComponentAdapter() {
            @Override
            public void componentResized(java.awt.event.ComponentEvent e) {
                SwingUtilities.invokeLater(() -> resizeColumns(table, scroll));
            }
        });
    }

    public static void resizeColumns(JTable table, JScrollPane scroll) {
        if (table.getColumnCount() == 0) {
            return;
        }
        FontMetrics headerFm = table.getTableHeader().getFontMetrics(table.getTableHeader().getFont());
        FontMetrics bodyFm = table.getFontMetrics(table.getFont());
        TableColumnModel model = table.getColumnModel();
        int[] preferred = new int[model.getColumnCount()];
        int totalPreferred = 0;
        for (int c = 0; c < model.getColumnCount(); c++) {
            String header = String.valueOf(table.getColumnName(c));
            int width = headerFm.stringWidth(header) + PAD + 8;
            int sampleRows = Math.min(table.getRowCount(), 80);
            for (int r = 0; r < sampleRows; r++) {
                Object value = table.getValueAt(r, c);
                String text = value == null ? "" : String.valueOf(value);
                width = Math.max(width, bodyFm.stringWidth(text) + PAD);
            }
            preferred[c] = Math.min(MAX_COL, Math.max(MIN_COL, width));
            totalPreferred += preferred[c];
        }
        int viewport = scroll.getViewport() == null ? 0 : scroll.getViewport().getWidth();
        if (viewport <= 0 && scroll.getWidth() > 0) {
            viewport = scroll.getWidth() - 24;
        }
        double scale = 1.0;
        if (viewport > totalPreferred && totalPreferred > 0) {
            scale = (double) viewport / (double) totalPreferred;
        }
        for (int c = 0; c < model.getColumnCount(); c++) {
            TableColumn col = model.getColumn(c);
            int w = (int) Math.round(preferred[c] * scale);
            w = Math.max(preferred[c], w);
            if (scale <= 1.0) {
                w = preferred[c];
            }
            col.setPreferredWidth(w);
            col.setMinWidth(Math.min(MIN_COL, w));
        }
        table.doLayout();
    }

    static boolean looksNumeric(String header) {
        if (header == null) {
            return false;
        }
        String h = header.toLowerCase(Locale.ROOT);
        for (String hint : NUMERIC_HINTS) {
            if (h.contains(hint)) {
                return true;
            }
        }
        return false;
    }

    static boolean looksStatus(String header) {
        if (header == null) {
            return false;
        }
        String h = header.toLowerCase(Locale.ROOT);
        for (String hint : STATUS_HINTS) {
            if (h.contains(hint)) {
                return true;
            }
        }
        return false;
    }

    static boolean isMarkerRow(Object markerValue) {
        if (markerValue == null) {
            return false;
        }
        String text = String.valueOf(markerValue).toUpperCase(Locale.ROOT);
        return text.contains("LUNCH") || text.contains("BREAK") || text.contains("NON-TEACHING");
    }

    private static final class ReportCellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
            Component c = super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            String text = value == null ? "" : String.valueOf(value);
            setToolTipText(text.isBlank() ? null : text);
            String header = table.getColumnName(column);
            if (looksNumeric(header)) {
                setHorizontalAlignment(SwingConstants.RIGHT);
            } else if (looksStatus(header)) {
                setHorizontalAlignment(SwingConstants.CENTER);
            } else {
                setHorizontalAlignment(SwingConstants.LEFT);
            }
            if (!isSelected) {
                boolean marker = false;
                for (int i = 0; i < table.getColumnCount(); i++) {
                    if ("Marker".equalsIgnoreCase(table.getColumnName(i))
                            && isMarkerRow(table.getValueAt(row, i))) {
                        marker = true;
                        break;
                    }
                }
                if (marker) {
                    c.setBackground(new Color(245, 242, 232));
                    c.setForeground(UiTheme.TEXT_SECONDARY);
                    c.setFont(table.getFont().deriveFont(Font.ITALIC));
                } else {
                    c.setBackground(table.getBackground());
                    c.setForeground(table.getForeground());
                    c.setFont(table.getFont());
                }
            }
            if (c instanceof JComponent jc) {
                jc.setToolTipText(text.isBlank() ? null : text);
            }
            return c;
        }

        @Override
        public JToolTip createToolTip() {
            return super.createToolTip();
        }
    }
}
