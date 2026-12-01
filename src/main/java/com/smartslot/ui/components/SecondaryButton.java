package com.smartslot.ui.components;

import com.smartslot.ui.theme.UiTheme;

import javax.swing.JButton;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Secondary (outlined) button with content-aware sizing so labels are never truncated.
 */
public final class SecondaryButton extends JButton {

  private static final int HEIGHT = 34;
  private static final int HORIZONTAL_PAD = 14;

  public SecondaryButton(String text) {
    super(text);
    setFont(UiTheme.font(13, Font.PLAIN));
    setForeground(UiTheme.PRIMARY_BLUE);
    setBackground(UiTheme.CARD_BG);
    setFocusPainted(true);
    setBorder(
        new CompoundBorder(
            new LineBorder(UiTheme.BORDER, 1, true),
            new EmptyBorder(5, HORIZONTAL_PAD, 5, HORIZONTAL_PAD)));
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
              setBackground(new Color(0xE0, 0xE7, 0xFF));
            }
          }

          @Override
          public void mouseExited(MouseEvent e) {
            setBackground(UiTheme.CARD_BG);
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
