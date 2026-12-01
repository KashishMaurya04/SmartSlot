package com.smartslot.ui.components;

import com.smartslot.ui.theme.UiTheme;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/**
 * Compact status dot with label (ok / warn / error / unknown). EDT only.
 */
public final class StatusIndicator extends JPanel {

  public enum State {
    OK,
    WARN,
    ERROR,
    UNKNOWN
  }

  private final Dot dot;
  private final JLabel text;

  public StatusIndicator(String label, State state) {
    super(new FlowLayout(FlowLayout.LEFT, 8, 0));
    setOpaque(false);
    setBorder(new EmptyBorder(2, 0, 2, 0));

    dot = new Dot();
    text = new JLabel(label);
    text.setFont(UiTheme.font(12, Font.PLAIN));
    text.setForeground(UiTheme.TEXT_PRIMARY);

    add(dot);
    add(text);
    setState(state);
  }

  public void setState(State state) {
    dot.setState(state);
    text.setForeground(state == State.UNKNOWN ? UiTheme.TEXT_SECONDARY : UiTheme.TEXT_PRIMARY);
    revalidate();
    repaint();
  }

  public void setText(String label) {
    text.setText(label);
  }

  @Override
  public void setToolTipText(String text) {
    super.setToolTipText(text);
    this.text.setToolTipText(text);
    this.dot.setToolTipText(text);
  }

  private static final class Dot extends JPanel {

    private State state = State.UNKNOWN;

    Dot() {
      setOpaque(false);
      setPreferredSize(new Dimension(10, 10));
    }

    void setState(State state) {
      this.state = state;
      repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
      super.paintComponent(g);
      Graphics2D g2 = (Graphics2D) g.create();
      try {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(colorFor(state));
        int d = Math.min(getWidth(), getHeight()) - 2;
        int x = (getWidth() - d) / 2;
        int y = (getHeight() - d) / 2;
        g2.fillOval(x, y, d, d);
      } finally {
        g2.dispose();
      }
    }

    private static Color colorFor(State state) {
      return switch (state) {
        case OK -> UiTheme.SUCCESS;
        case WARN -> UiTheme.WARNING;
        case ERROR -> UiTheme.ERROR;
        case UNKNOWN -> UiTheme.TEXT_SECONDARY;
      };
    }
  }
}