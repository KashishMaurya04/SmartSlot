package com.smartslot.ui.components;

import com.smartslot.ui.theme.UiTheme;

import javax.swing.JButton;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Primary action button with content-aware sizing so labels are never truncated.
 */
public final class PrimaryButton extends JButton {

  private static final int HEIGHT = 34;
  private static final int HORIZONTAL_PAD = 16;

  public PrimaryButton(String text) {
    super(text);
    setFont(UiTheme.font(13, Font.BOLD));
    setForeground(Color.WHITE);
    setBackground(UiTheme.PRIMARY_BLUE);
    setFocusPainted(true);
    setBorder(new EmptyBorder(6, HORIZONTAL_PAD, 6, HORIZONTAL_PAD));
    setMargin(new Insets(0, 0, 0, 0));
    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    setOpaque(true);
    getAccessibleContext().setAccessibleName(text);
    setToolTipText(text);

    addMouseListener(
        new MouseAdapter() {
          @Override
          public void mouseEntered(MouseEvent e) {
            if (isEnabled()) {
              setBackground(UiTheme.HOVER_BLUE);
            }
          }

          @Override
          public void mouseExited(MouseEvent e) {
            setBackground(UiTheme.PRIMARY_BLUE);
          }
        });
  }

  @Override
  public Dimension getPreferredSize() {
    return contentSize(super.getPreferredSize());
  }

  @Override
  public Dimension getMinimumSize() {
    return contentSize(super.getMinimumSize());
  }

  private Dimension contentSize(Dimension base) {
    FontMetrics fm = getFontMetrics(getFont());
    String label = getText() == null ? "" : getText();
    Insets in = getInsets();
    int width = fm.stringWidth(label) + in.left + in.right + 8;
    int height = Math.max(HEIGHT, base == null ? HEIGHT : base.height);
    return new Dimension(Math.max(width, 72), height);
  }
}
