package com.smartslot.ui.components;

import com.smartslot.ui.theme.UiTheme;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * Labelled form control with optional validation message. Construct and update on the EDT.
 */
public final class FormField extends JPanel {

  private final JLabel label;
  private final JLabel errorLabel;

  public FormField(String labelText, JComponent field) {
    super(new BorderLayout(0, 6));
    setOpaque(false);

    label = new JLabel(labelText);
    label.setFont(UiTheme.font(12, Font.BOLD));
    label.setForeground(UiTheme.TEXT_SECONDARY);

    errorLabel = new JLabel(" ");
    errorLabel.setFont(UiTheme.font(11, Font.PLAIN));
    errorLabel.setForeground(UiTheme.ERROR);

    JPanel stack = new JPanel(new GridLayout(2, 1, 0, 4));
    stack.setOpaque(false);
    stack.add(field);
    stack.add(errorLabel);

    add(label, BorderLayout.NORTH);
    add(stack, BorderLayout.CENTER);
  }

  public void setError(String message) {
    if (message == null || message.isBlank()) {
      errorLabel.setText(" ");
      errorLabel.setForeground(UiTheme.TEXT_SECONDARY);
    } else {
      errorLabel.setText(message);
      errorLabel.setForeground(UiTheme.ERROR);
    }
  }

  public JLabel getLabel() {
    return label;
  }
}