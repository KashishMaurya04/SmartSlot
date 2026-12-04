package com.smartslot.ui.components;

import com.smartslot.ui.theme.ButtonStyles;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.JButton;
import javax.swing.border.EmptyBorder;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.ActionListener;

/**
 * Left-navigation item. Selected / hover / focus fills are FlatLaf styles so white labels
 * never sit on the global near-white {@code Button.focusedBackground} wash.
 */
public final class SidebarItem extends JButton {

  private boolean selected;

  public SidebarItem(String label, String moduleKey, ActionListener onSelect) {
    super(label);
    putClientProperty("moduleKey", moduleKey);
    setFont(UiTheme.font(13, Font.PLAIN));
    setHorizontalAlignment(LEFT);
    setBorder(new EmptyBorder(7, 12, 7, 12));
    setContentAreaFilled(true);
    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    setMargin(new Insets(0, 0, 0, 0));
    setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
    setAlignmentX(LEFT_ALIGNMENT);
    getAccessibleContext().setAccessibleName(label);
    applyStyle();
    addActionListener(onSelect);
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
    setFont(UiTheme.font(13, selected ? Font.BOLD : Font.PLAIN));
    ButtonStyles.applySidebar(this, selected);
  }
}
