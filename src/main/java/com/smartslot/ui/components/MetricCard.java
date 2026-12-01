package com.smartslot.ui.components;

import com.smartslot.ui.theme.UiTheme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * Compact KPI card with title, value, and subtitle.
 */
public final class MetricCard extends JPanel {

  private final JLabel titleLabel;
  private final JLabel valueLabel;
  private final JLabel subtitleLabel;

  public MetricCard(String title, String value, String subtitle) {
    super(new BorderLayout());
    setBackground(UiTheme.CARD_BG);
    setBorder(
        new CompoundBorder(
            BorderFactory.createLineBorder(UiTheme.BORDER),
            new EmptyBorder(10, 12, 10, 12)));

    titleLabel = new JLabel(title);
    titleLabel.setFont(UiTheme.font(11, Font.PLAIN));
    titleLabel.setForeground(UiTheme.TEXT_SECONDARY);

    valueLabel = new JLabel(value);
    valueLabel.setFont(UiTheme.font(22, Font.BOLD));
    valueLabel.setForeground(UiTheme.TEXT_PRIMARY);

    subtitleLabel = new JLabel(subtitle);
    subtitleLabel.setFont(UiTheme.font(10, Font.PLAIN));
    subtitleLabel.setForeground(UiTheme.TEXT_SECONDARY);

    JPanel text = new JPanel(new GridLayout(3, 1, 0, 2));
    text.setOpaque(false);
    text.add(titleLabel);
    text.add(valueLabel);
    text.add(subtitleLabel);
    add(text, BorderLayout.CENTER);
  }

  public void setValues(String title, String value, String subtitle) {
    titleLabel.setText(title);
    valueLabel.setText(value);
    subtitleLabel.setText(subtitle == null ? "" : subtitle);
  }
}
