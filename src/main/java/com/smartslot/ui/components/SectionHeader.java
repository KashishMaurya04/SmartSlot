package com.smartslot.ui.components;

import com.smartslot.ui.theme.UiTheme;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Font;

/**
 * Section title with optional description. Construct on the EDT.
 */
public final class SectionHeader extends JPanel {

  private final JLabel title;
  private final JLabel description;

  public SectionHeader(String titleText, String descriptionText) {
    super(new BorderLayout(0, 4));
    setOpaque(false);
    setBorder(new EmptyBorder(0, 0, 12, 0));

    title = new JLabel(titleText);
    title.setFont(UiTheme.font(18, Font.BOLD));
    title.setForeground(UiTheme.TEXT_PRIMARY);

    description = new JLabel(descriptionText == null ? "" : descriptionText);
    description.setFont(UiTheme.font(13, Font.PLAIN));
    description.setForeground(UiTheme.TEXT_SECONDARY);

    add(title, BorderLayout.NORTH);
    if (descriptionText != null && !descriptionText.isBlank()) {
      add(description, BorderLayout.CENTER);
    }
  }

  public void setTitle(String text) {
    title.setText(text);
  }

  public void setDescription(String text) {
    description.setText(text == null ? "" : text);
    description.setVisible(text != null && !text.isBlank());
  }
}