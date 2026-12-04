package com.smartslot.ui.components;

import com.smartslot.ui.theme.UiTheme;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Font;

/**
 * Empty-state message for lists and workspaces. EDT only.
 */
public final class EmptyStatePanel extends JPanel {

  private final JLabel title;
  private final JLabel detail;

  public EmptyStatePanel(String titleText, String detailText) {
    super(new BorderLayout());
    setOpaque(false);
    setBorder(new EmptyBorder(20, 16, 20, 16));

    title = new JLabel(titleText, SwingConstants.CENTER);
    title.setFont(UiTheme.font(16, Font.BOLD));
    title.setForeground(UiTheme.TEXT_PRIMARY);

    detail = new JLabel(detailText, SwingConstants.CENTER);
    detail.setFont(UiTheme.font(13, Font.PLAIN));
    detail.setForeground(UiTheme.TEXT_SECONDARY);

    JPanel stack = new JPanel();
    stack.setOpaque(false);
    stack.setLayout(new javax.swing.BoxLayout(stack, javax.swing.BoxLayout.Y_AXIS));
    title.setAlignmentX(CENTER_ALIGNMENT);
    detail.setAlignmentX(CENTER_ALIGNMENT);
    stack.add(title);
    stack.add(javax.swing.Box.createVerticalStrut(8));
    stack.add(detail);

    add(stack, BorderLayout.CENTER);
  }

  public void setTitle(String text) {
    title.setText(text);
  }

  public void setDetail(String text) {
    detail.setText(text);
  }
}