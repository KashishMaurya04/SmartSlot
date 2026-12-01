package com.smartslot.ui.components;

import com.smartslot.ui.theme.UiTheme;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

/**
 * Simple indeterminate loading placeholder. Construct and show/hide on the EDT.
 */
public final class LoadingPanel extends JPanel implements ActionListener {

  private final Spinner spinner;
  private final JLabel message;

  public LoadingPanel(String messageText) {
    super(new BorderLayout());
    setOpaque(false);
    setBorder(new EmptyBorder(32, 32, 32, 32));

    spinner = new Spinner();
    message = new JLabel(messageText, SwingConstants.CENTER);
    message.setFont(UiTheme.font(14, Font.PLAIN));
    message.setForeground(UiTheme.TEXT_SECONDARY);

    JPanel center = new JPanel(new BorderLayout(0, 16));
    center.setOpaque(false);
    center.add(spinner, BorderLayout.NORTH);
    center.add(message, BorderLayout.CENTER);
    add(center, BorderLayout.CENTER);
  }

  public void setMessage(String text) {
    message.setText(text);
  }

  public void start() {
    spinner.start(this);
  }

  public void stop() {
    spinner.stop();
  }

  @Override
  public void actionPerformed(ActionEvent e) {
    spinner.tick();
    repaint();
  }

  private static final class Spinner extends JPanel {

    private int angle;
    private javax.swing.Timer timer;

    Spinner() {
      setOpaque(false);
      setPreferredSize(new Dimension(48, 48));
    }

    void start(ActionListener listener) {
      stop();
      timer = new javax.swing.Timer(50, listener);
      timer.start();
    }

    void stop() {
      if (timer != null) {
        timer.stop();
        timer = null;
      }
    }

    void tick() {
      angle = (angle + 12) % 360;
    }

    @Override
    protected void paintComponent(Graphics g) {
      super.paintComponent(g);
      Graphics2D g2 = (Graphics2D) g.create();
      try {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int size = Math.min(getWidth(), getHeight()) - 8;
        int x = (getWidth() - size) / 2;
        int y = (getHeight() - size) / 2;
        g2.setStroke(new java.awt.BasicStroke(4f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
        g2.setColor(UiTheme.BORDER);
        g2.drawOval(x, y, size, size);
        g2.setColor(UiTheme.PRIMARY_BLUE);
        g2.drawArc(x, y, size, size, angle, 90);
      } finally {
        g2.dispose();
      }
    }
  }
}