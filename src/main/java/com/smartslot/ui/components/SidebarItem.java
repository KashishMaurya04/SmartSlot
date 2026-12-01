package com.smartslot.ui.components;

import com.smartslot.ui.theme.UiTheme;

import javax.swing.JButton;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Left-navigation item with selected and hover states. EDT only.
 */
public final class SidebarItem extends JButton {

  private static final Color IDLE_FG = new Color(0xCB, 0xD5, 0xE1);
  private static final Color HOVER_BG = new Color(0x1B, 0x33, 0x55);
  private static final Color SELECTED_BG = new Color(0x1E, 0x3A, 0x5F);

  private boolean selected;
  private boolean hovering;

  public SidebarItem(String label, String moduleKey, ActionListener onSelect) {
    super(label);
    putClientProperty("moduleKey", moduleKey);
    setFont(UiTheme.font(13, Font.PLAIN));
    setHorizontalAlignment(LEFT);
    setFocusPainted(true);
    setBorder(new EmptyBorder(7, 12, 7, 12));
    setContentAreaFilled(true);
    setOpaque(true);
    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    setMargin(new Insets(0, 0, 0, 0));
    setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
    setAlignmentX(LEFT_ALIGNMENT);
    getAccessibleContext().setAccessibleName(label);
    applyStyle();
    addActionListener(onSelect);
    addMouseListener(
        new MouseAdapter() {
          @Override
          public void mouseEntered(MouseEvent e) {
            hovering = true;
            applyStyle();
          }

          @Override
          public void mouseExited(MouseEvent e) {
            hovering = false;
            applyStyle();
          }
        });
  }

  public String getModuleKey() {
    return (String) getClientProperty("moduleKey");
  }

  public void setSelected(boolean selected) {
    this.selected = selected;
    applyStyle();
  }

  public boolean isItemSelected() {
    return selected;
  }

  private void applyStyle() {
    if (selected) {
      setBackground(SELECTED_BG);
      setForeground(Color.WHITE);
      setFont(UiTheme.font(13, Font.BOLD));
    } else if (hovering) {
      setBackground(HOVER_BG);
      setForeground(Color.WHITE);
      setFont(UiTheme.font(13, Font.PLAIN));
    } else {
      setBackground(UiTheme.PRIMARY_NAVY);
      setForeground(IDLE_FG);
      setFont(UiTheme.font(13, Font.PLAIN));
    }
  }
}
