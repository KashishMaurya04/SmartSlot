package com.smartslot.ui.components;

import com.smartslot.config.AppConfig;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;

/**
 * Top application bar for the authenticated shell. EDT only.
 * Action buttons use content-aware sizing and are not compressed by meta labels.
 */
public final class ApplicationHeader extends JPanel {

  private final JLabel userLabel;
  private final JLabel termLabel;
  private final JLabel dateLabel;
  private final PrimaryButton refreshButton;
  private final SecondaryButton logoutButton;

  public ApplicationHeader(String displayName, Runnable onRefresh, Runnable onLogout) {
    super(new BorderLayout(16, 0));
    setBackground(UiTheme.CARD_BG);
    setBorder(
        javax.swing.BorderFactory.createCompoundBorder(
            javax.swing.BorderFactory.createMatteBorder(0, 0, 1, 0, UiTheme.BORDER),
            new EmptyBorder(10, 16, 10, 16)));

    JLabel brand = new JLabel(AppConfig.APP_NAME);
    brand.setFont(UiTheme.font(18, Font.BOLD));
    brand.setForeground(UiTheme.PRIMARY_NAVY);

    JLabel subtitle = new JLabel(AppConfig.APP_SUBTITLE);
    subtitle.setFont(UiTheme.font(11, Font.PLAIN));
    subtitle.setForeground(UiTheme.TEXT_SECONDARY);

    JPanel brandStack = new JPanel();
    brandStack.setOpaque(false);
    brandStack.setLayout(new BoxLayout(brandStack, BoxLayout.Y_AXIS));
    brandStack.add(brand);
    brandStack.add(Box.createVerticalStrut(2));
    brandStack.add(subtitle);

    userLabel = new JLabel(displayName == null ? "" : displayName);
    userLabel.setFont(UiTheme.font(12, Font.PLAIN));
    userLabel.setForeground(UiTheme.TEXT_PRIMARY);

    termLabel = new JLabel("—");
    termLabel.setFont(UiTheme.font(12, Font.BOLD));
    termLabel.setForeground(UiTheme.TEXT_PRIMARY);

    dateLabel = new JLabel("—");
    dateLabel.setFont(UiTheme.font(12, Font.PLAIN));
    dateLabel.setForeground(UiTheme.TEXT_SECONDARY);

    refreshButton = new PrimaryButton("Refresh");
    refreshButton.getAccessibleContext().setAccessibleName("Refresh dashboard");
    refreshButton.addActionListener(e -> onRefresh.run());

    logoutButton = new SecondaryButton("Logout");
    logoutButton.getAccessibleContext().setAccessibleName("Logout");
    logoutButton.addActionListener(e -> onLogout.run());

    JPanel meta = new JPanel();
    meta.setOpaque(false);
    meta.setLayout(new BoxLayout(meta, BoxLayout.X_AXIS));
    meta.add(userLabel);
    meta.add(Box.createRigidArea(new Dimension(12, 0)));
    meta.add(termLabel);
    meta.add(Box.createRigidArea(new Dimension(12, 0)));
    meta.add(dateLabel);

    JPanel actions = new JPanel();
    actions.setOpaque(false);
    actions.setLayout(new BoxLayout(actions, BoxLayout.X_AXIS));
    actions.add(refreshButton);
    actions.add(Box.createRigidArea(new Dimension(8, 0)));
    actions.add(logoutButton);

    JPanel east = new JPanel(new BorderLayout(16, 0));
    east.setOpaque(false);
    east.add(meta, BorderLayout.CENTER);
    east.add(actions, BorderLayout.EAST);

    add(brandStack, BorderLayout.WEST);
    add(east, BorderLayout.EAST);
  }

  public void setUserDisplayName(String name) {
    userLabel.setText(name);
  }

  public void setTermSummary(String summary) {
    termLabel.setText(summary == null ? "—" : summary);
  }

  public void setDateText(String date) {
    dateLabel.setText(date == null ? "—" : date);
  }

  public PrimaryButton getRefreshButton() {
    return refreshButton;
  }
}
