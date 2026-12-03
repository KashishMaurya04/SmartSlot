package com.smartslot.ui.components;

import com.smartslot.ui.theme.UiTheme;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.event.ActionEvent;

/**
 * Password field with show/hide toggle. EDT only; never log password contents.
 */
public final class PasswordFieldPanel extends JPanel {

  private final JPasswordField field;
  private final JButton toggle;
  private boolean visible;

  public PasswordFieldPanel(int columns) {
    super(new BorderLayout(4, 0));
    setOpaque(false);
    setBorder(
        new CompoundBorder(
            new LineBorder(UiTheme.BORDER, 1, true), new EmptyBorder(2, 8, 2, 4)));

    field = new JPasswordField(columns);
    field.setFont(UiTheme.font(13, Font.PLAIN));
    field.setBorder(new EmptyBorder(6, 4, 6, 4));

    toggle = new JButton("Show");
    toggle.setFont(UiTheme.font(11, Font.PLAIN));
    toggle.setFocusPainted(false);
    toggle.setContentAreaFilled(false);
    toggle.setBorderPainted(false);
    toggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    toggle.setForeground(UiTheme.PRIMARY_BLUE);
    toggle.setMargin(new java.awt.Insets(0, 8, 0, 4));
    toggle.addActionListener(this::toggleVisibility);

    add(field, BorderLayout.CENTER);
    add(toggle, BorderLayout.EAST);
  }

  public JPasswordField getPasswordField() {
    return field;
  }

  public char[] getPassword() {
    return field.getPassword();
  }

  public void clearPassword() {
    field.setText("");
    if (visible) {
      visible = false;
      field.setEchoChar('•');
      toggle.setText("Show");
    }
  }

  public void setEnabled(boolean enabled) {
    super.setEnabled(enabled);
    field.setEnabled(enabled);
    toggle.setEnabled(enabled);
  }

  private void toggleVisibility(ActionEvent e) {
    visible = !visible;
    char[] pw = field.getPassword();
    if (visible) {
      field.setEchoChar((char) 0);
      toggle.setText("Hide");
    } else {
      field.setEchoChar('•');
      toggle.setText("Show");
    }
    field.setText(new String(pw));
    java.util.Arrays.fill(pw, '\0');
    field.setCaretPosition(field.getText().length());
  }
}