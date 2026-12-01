package com.smartslot.app;

import com.formdev.flatlaf.FlatLightLaf;
import com.smartslot.config.AppConfig;
import com.smartslot.controller.DesktopApplicationController;
import com.smartslot.ui.theme.UiTheme;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * SmartSlot application entry point — launches the login experience on the EDT.
 * <p>
 * No JDBC connection is opened until authentication or dashboard work requires it.
 * Administrator accounts are never auto-created; use {@code AdminBootstrap} with authorization.
 */
public final class SmartSlotApplication {

    private static final Logger log = LoggerFactory.getLogger(SmartSlotApplication.class);

    private SmartSlotApplication() {
    }

    public static void main(String[] args) {
        try {
            AppConfig config = AppConfig.fromEnvironment();
            log.info("Starting {} {}", AppConfig.APP_NAME, AppConfig.APP_VERSION);
            log.info("Database config complete: {}", config.isDatabaseConfigComplete());

            if (!FlatLightLaf.setup()) {
                log.warn("FlatLaf setup returned false; continuing with current Look and Feel");
            }

            ApplicationContext context = new ApplicationContext(config);
            DesktopApplicationController controller = new DesktopApplicationController(context);

            SwingUtilities.invokeLater(() -> {
                try {
                    UiTheme.applyFlatLafDefaults();
                    controller.start();
                    log.info("Login window displayed");
                } catch (RuntimeException uiEx) {
                    log.error("Failed to display SmartSlot UI", uiEx);
                    JOptionPane.showMessageDialog(
                            null,
                            "SmartSlot UI failed to start. See logs for details.",
                            AppConfig.APP_NAME,
                            JOptionPane.ERROR_MESSAGE);
                    System.exit(1);
                }
            });
        } catch (Exception ex) {
            log.error("Failed to start SmartSlot", ex);
            System.err.println("SmartSlot failed to start. See logs for details.");
            System.exit(1);
        }
    }
}
