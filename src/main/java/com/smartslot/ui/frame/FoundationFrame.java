package com.smartslot.ui.frame;

import com.smartslot.config.AppConfig;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * Minimal Phase 1 smoke-test window confirming the application foundation starts.
 * Full dashboard, login, and navigation arrive in later phases.
 */
public final class FoundationFrame extends JFrame {

    public FoundationFrame() {
        super(AppConfig.APP_NAME);
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(520, 280));
        setLocationRelativeTo(null);
        setContentPane(buildContent());
        pack();
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBorder(BorderFactory.createEmptyBorder(28, 32, 28, 32));

        JLabel title = new JLabel(AppConfig.APP_NAME, SwingConstants.CENTER);
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));

        JLabel subtitle = new JLabel(AppConfig.APP_SUBTITLE, SwingConstants.CENTER);
        subtitle.setFont(subtitle.getFont().deriveFont(Font.PLAIN, 14f));

        JLabel version = new JLabel("Version " + AppConfig.APP_VERSION, SwingConstants.CENTER);
        version.setFont(version.getFont().deriveFont(Font.PLAIN, 12f));

        JLabel status = new JLabel(
                "Application foundation is running. Database connectivity is deferred to Phase 2.",
                SwingConstants.CENTER);
        status.setFont(status.getFont().deriveFont(Font.PLAIN, 12f));

        JPanel header = new JPanel(new GridLayout(3, 1, 0, 6));
        header.setOpaque(false);
        header.add(title);
        header.add(subtitle);
        header.add(version);

        root.add(header, BorderLayout.NORTH);
        root.add(status, BorderLayout.CENTER);
        return root;
    }
}
