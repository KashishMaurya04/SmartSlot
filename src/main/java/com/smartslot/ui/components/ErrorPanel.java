package com.smartslot.ui.components;

import com.smartslot.ui.theme.UiTheme;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * User-friendly error surface without stack traces. EDT only.
 */
public final class ErrorPanel extends JPanel {

  private final JLabel headline;
  private final JTextArea body;

  public ErrorPanel(String headlineText, String message) {
    super(new BorderLayout(0, 12));
    setBackground(UiTheme.CARD_BG);
    setBorder(
        new CompoundBorder(
            new LineBorder(UiTheme.ERROR, 1),
            new EmptyBorder(20, 20, 20, 20)));

    headline = new JLabel(headlineText);
    headline.setFont(UiTheme.font(16, Font.BOLD));
    headline.setForeground(UiTheme.ERROR);

    body = new JTextArea(message);
    body.setFont(UiTheme.font(13, Font.PLAIN));
    body.setForeground(UiTheme.TEXT_PRIMARY);
    body.setBackground(UiTheme.CARD_BG);
    body.setEditable(false);
    body.setLineWrap(true);
    body.setWrapStyleWord(true);
    body.setBorder(null);

    JPanel north = new JPanel(new GridLayout(1, 1));
    north.setOpaque(false);
    north.add(headline);
    add(north, BorderLayout.NORTH);
    add(body, BorderLayout.CENTER);
  }

  public void setContent(String headlineText, String message) {
    headline.setText(headlineText);
    body.setText(message);
  }
}