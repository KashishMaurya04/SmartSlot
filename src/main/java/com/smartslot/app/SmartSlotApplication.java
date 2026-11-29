package com.smartslot.app;

import com.formdev.flatlaf.FlatLightLaf;
import com.smartslot.config.AppConfig;
import com.smartslot.ui.frame.FoundationFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * SmartSlot application entry point.
 * <p>
 * Phase 1 responsibilities: configure FlatLaf, start Swing on the EDT,
 * and show the foundation smoke-test window. No JDBC connection is opened.
 */
public final class SmartSlotApplication {

    private static final Logger log = LoggerFactory.getLogger(SmartSlotApplication.class);

    private SmartSlotApplication() {
    }

    public static void main(String[] args) {
        try {
            AppConfig config = AppConfig.fromEnvironment();
            log.info("Starting {} {}", AppConfig.APP_NAME, AppConfig.APP_VERSION);
            log.info("Database config complete for later phases: {}", config.isDatabaseConfigComplete());

            if (!FlatLightLaf.setup()) {
                log.warn("FlatLaf setup returned false; continuing with current Look and Feel");
            }
            UIManager.put("Button.arc", 8);
            UIManager.put("Component.arc", 8);

            SwingUtilities.invokeLater(() -> {
                try {
                    FoundationFrame frame = new FoundationFrame();
                    frame.setVisible(true);
                    log.info("Foundation window displayed");
                } catch (RuntimeException uiEx) {
                    log.error("Failed to display foundation window", uiEx);
                    System.err.println("SmartSlot UI failed to start. See logs for details.");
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
