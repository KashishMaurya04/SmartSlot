package com.smartslot.ui.components;

import com.smartslot.ui.theme.UiTheme;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Frame;
import java.awt.Window;
import java.util.Objects;

/**
 * Modal confirmation helper. Invoke {@link #confirm} on the EDT.
 */
public final class ConfirmationDialog {

  private ConfirmationDialog() {}

  /**
   * Shows a confirm/cancel dialog centered on the owner. Returns true when the user confirms.
   */
  public static boolean confirm(
      Window owner, String title, String message, String confirmLabel, String cancelLabel) {
    Objects.requireNonNull(owner, "owner");
    if (!SwingUtilities.isEventDispatchThread()) {
      throw new IllegalStateException("ConfirmationDialog.confirm must run on the EDT");
    }

    final boolean[] result = {false};
    Frame frame = owner instanceof Frame ? (Frame) owner : null;
    Dialog dialogOwner = owner instanceof Dialog ? (Dialog) owner : null;
    JDialog dialog =
        frame != null
            ? new JDialog(frame, title, true)
            : new JDialog(dialogOwner, title, true);
    dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
    dialog.setLayout(new BorderLayout(0, 16));
    dialog.getContentPane().setBackground(UiTheme.CARD_BG);

    JLabel body = new JLabel("<html><body style='width:320px'>" + escapeHtml(message) + "</body></html>");
    body.setFont(UiTheme.font(13, Font.PLAIN));
    body.setBorder(new EmptyBorder(20, 20, 0, 20));

    JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    buttons.setOpaque(false);
    buttons.setBorder(new EmptyBorder(0, 12, 16, 12));

    SecondaryButton cancel = new SecondaryButton(cancelLabel);
    PrimaryButton confirm = new PrimaryButton(confirmLabel);

    cancel.addActionListener(e -> dialog.dispose());
    confirm.addActionListener(
        e -> {
          result[0] = true;
          dialog.dispose();
        });

    buttons.add(cancel);
    buttons.add(confirm);

    dialog.add(body, BorderLayout.CENTER);
    dialog.add(buttons, BorderLayout.SOUTH);
    dialog.getRootPane().setDefaultButton(confirm);
    dialog.pack();
    dialog.setLocationRelativeTo(owner);
    dialog.setVisible(true);
    return result[0];
  }

  public static boolean confirm(Window owner, String title, String message) {
    return confirm(owner, title, message, "Confirm", "Cancel");
  }

  private static String escapeHtml(String text) {
    if (text == null) {
      return "";
    }
    return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }
}