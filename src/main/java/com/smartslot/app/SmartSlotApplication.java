package com.smartslot.app;

import com.formdev.flatlaf.FlatLightLaf;
import com.smartslot.config.AppConfig;
import com.smartslot.config.AppConfigResolver;
import com.smartslot.config.ResolvedAppConfig;
import com.smartslot.controller.DesktopApplicationController;
import com.smartslot.db.DatabaseConnectionMessages;
import com.smartslot.db.DatabaseStartupVerifier;
import com.smartslot.ui.auth.DatabaseSetupDialog;
import com.smartslot.ui.theme.UiTheme;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.util.concurrent.atomic.AtomicReference;

/**
 * SmartSlot application entry point — launches the login experience on the EDT.
 * <p>
 * Configuration precedence: explicit {@code SMARTSLOT_DB_*} environment variables, otherwise
 * the per-user local store under {@code %LOCALAPPDATA%\\SmartSlot} (password via Windows DPAPI).
 * Incomplete explicit environment configuration never falls back to the local store.
 * <p>
 * Preferred launch: {@code .\\Start-SmartSlot.ps1} or {@code mvn -q exec:java}.
 */
public final class SmartSlotApplication {

    private static final Logger log = LoggerFactory.getLogger(SmartSlotApplication.class);

    private SmartSlotApplication() {
    }

    public static void main(String[] args) {
        try {
            if (!FlatLightLaf.setup()) {
                log.warn("FlatLaf setup returned false; continuing with current Look and Feel");
            }

            AppConfigResolver resolver = AppConfigResolver.createDefault();
            AtomicReference<AppConfig> configRef = new AtomicReference<>();

            SwingUtilities.invokeAndWait(() -> {
                UiTheme.applyFlatLafDefaults();
                AppConfig config = ensureUsableConfiguration(resolver);
                configRef.set(config);
            });

            AppConfig config = configRef.get();
            if (config == null || !config.isDatabaseConfigComplete()) {
                log.error("Startup aborted: database configuration incomplete");
                System.err.println(DatabaseConnectionMessages.CONFIGURATION_MISSING);
                System.exit(1);
                return;
            }

            log.info("Starting {} {}", AppConfig.APP_NAME, AppConfig.APP_VERSION);
            log.info("Database config complete: {} source resolved before ApplicationContext", true);

            ApplicationContext context = new ApplicationContext(config);
            DesktopApplicationController controller =
                    new DesktopApplicationController(context, resolver.localRepository());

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
                    ApplicationLifecycle.shutdown(context, 1);
                }
            });
        } catch (Exception ex) {
            log.error("Failed to start SmartSlot", ex);
            System.err.println("SmartSlot failed to start. See logs for details.");
            System.exit(1);
        }
    }

    /**
     * Resolves configuration, offers setup/recovery UI when needed, and verifies connectivity.
     */
    static AppConfig ensureUsableConfiguration(AppConfigResolver resolver) {
        ResolvedAppConfig resolved = resolver.resolve();
        AppConfig config = resolved.config();

        if (resolved.source() == com.smartslot.config.ConfigSource.ENVIRONMENT
                && !config.isDatabaseConfigComplete()) {
            JOptionPane.showMessageDialog(
                    null,
                    DatabaseConnectionMessages.CONFIGURATION_INCOMPLETE
                            + "\nExplicit SMARTSLOT_DB_* environment variables are set; "
                            + "local saved credentials will not be used as a fallback.\n"
                            + "Fix the environment variables or unset them to use Database settings.",
                    AppConfig.APP_NAME,
                    JOptionPane.ERROR_MESSAGE);
            return config;
        }

        if (!config.isDatabaseConfigComplete()) {
            DatabaseSetupDialog.SetupResult setup =
                    DatabaseSetupDialog.showForStartup(resolver.localRepository());
            if (!setup.saved() || setup.config() == null) {
                return AppConfig.of(AppConfig.DEFAULT_DB_URL, "smartslot_app", null);
            }
            config = setup.config();
        }

        DatabaseStartupVerifier.StartupVerificationResult verification =
                DatabaseStartupVerifier.verify(config);
        if (verification.healthy()) {
            log.info("Startup database verification succeeded: {}", verification.userMessage());
            return config;
        }

        log.warn("Startup database verification failed: {}", verification.userMessage());
        int choice = JOptionPane.showOptionDialog(
                null,
                verification.userMessage()
                        + "\n\nOpen Database settings to correct the connection?",
                AppConfig.APP_NAME + " — Database unavailable",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE,
                null,
                new Object[]{"Database settings", "Exit"},
                "Database settings");
        if (choice != 0) {
            return AppConfig.of(AppConfig.DEFAULT_DB_URL, "smartslot_app", null);
        }

        DatabaseSetupDialog.SetupResult recovery =
                DatabaseSetupDialog.showForStartup(resolver.localRepository());
        if (recovery.saved() && recovery.config() != null) {
            return recovery.config();
        }

        // Operator may have tested without saving while env is still incomplete.
        ResolvedAppConfig afterRecovery = resolver.resolve();
        return afterRecovery.config();
    }
}
