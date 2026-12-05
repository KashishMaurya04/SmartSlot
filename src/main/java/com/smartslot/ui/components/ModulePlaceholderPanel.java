package com.smartslot.ui.components;

import com.smartslot.ui.theme.UiTheme;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Font;

/**
 * Fallback panel when a workspace module is not registered for the current session. EDT only.
 */
public final class ModulePlaceholderPanel extends JPanel {

  public ModulePlaceholderPanel(
      String moduleName, String description, String plannedPhase, Runnable backToDashboard) {
    super(new BorderLayout());
    setOpaque(false);
    setBorder(new EmptyBorder(16, 16, 16, 16));

    SectionHeader header = new SectionHeader(moduleName, description);

    JLabel phase = new JLabel(
        "This module is not available in the current session"
            + (plannedPhase == null || plannedPhase.isBlank() ? "." : " (" + plannedPhase + ")."));
    phase.setFont(UiTheme.font(13, Font.ITALIC));
    phase.setForeground(UiTheme.TEXT_SECONDARY);

    SecondaryButton back = new SecondaryButton("Back to Dashboard");
    back.addActionListener(e -> backToDashboard.run());

    JPanel card = new JPanel(new BorderLayout(0, 12));
    card.setOpaque(true);
    card.setBackground(UiTheme.CARD_BG);
    card.setBorder(javax.swing.BorderFactory.createCompoundBorder(
        javax.swing.BorderFactory.createLineBorder(UiTheme.BORDER),
        new EmptyBorder(16, 16, 16, 16)));
    card.add(header, BorderLayout.NORTH);
    JPanel south = new JPanel(new BorderLayout(0, 12));
    south.setOpaque(false);
    south.add(phase, BorderLayout.NORTH);
    south.add(back, BorderLayout.WEST);
    card.add(south, BorderLayout.SOUTH);

    add(card, BorderLayout.NORTH);
  }
}