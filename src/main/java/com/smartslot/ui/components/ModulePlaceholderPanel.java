package com.smartslot.ui.components;

import com.smartslot.ui.theme.UiTheme;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * Placeholder for modules not yet implemented. EDT only.
 */
public final class ModulePlaceholderPanel extends JPanel {

  public ModulePlaceholderPanel(
      String moduleName, String description, String plannedPhase, Runnable backToDashboard) {
    super(new BorderLayout());
    setOpaque(false);
    setBorder(new EmptyBorder(24, 24, 24, 24));

    SectionHeader header = new SectionHeader(moduleName, description);

    JLabel phase = new JLabel("Planned for " + plannedPhase);
    phase.setFont(UiTheme.font(13, Font.ITALIC));
    phase.setForeground(UiTheme.TEXT_SECONDARY);

    SecondaryButton back = new SecondaryButton("Back to Dashboard");
    back.addActionListener(e -> backToDashboard.run());

    JPanel stack = new JPanel(new GridLayout(3, 1, 0, 12));
    stack.setOpaque(false);
    stack.add(header);
    stack.add(phase);
    stack.add(back);

    add(stack, BorderLayout.NORTH);
  }
}