package com.smartslot.tools;

import com.smartslot.app.ApplicationContext;
import com.smartslot.config.AppConfig;
import com.smartslot.service.AdminBootstrapService;
import com.smartslot.ui.theme.UiTheme;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import java.awt.GridLayout;
import java.io.Console;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Explicit operator utility to create the first ADMIN account.
 * <p>
 * Does not accept passwords via command-line arguments.
 * Does not run automatically from the main application.
 *
 * <pre>
 * mvn -q exec:java "-Dexec.mainClass=com.smartslot.tools.AdminBootstrap"
 * </pre>
 *
 * Requires separate operator authorization before live use.
 */
public final class AdminBootstrap {

    private AdminBootstrap() {
    }

    public static void main(String[] args) {
        System.out.println("SmartSlot AdminBootstrap");
        System.out.println("This utility creates the FIRST administrator only.");
        System.out.println("Do not run without explicit operator authorization.");
        try {
            AppConfig config = AppConfig.fromEnvironment();
            if (!config.isDatabaseConfigComplete()) {
                System.err.println("CONFIG_ERROR: SMARTSLOT_DB_* incomplete. Do not paste passwords into chat.");
                System.exit(2);
            }
            ApplicationContext context = new ApplicationContext(config);
            int code = runInteractive(context);
            System.exit(code);
        } catch (Exception ex) {
            System.err.println("BOOTSTRAP_ERROR: " + safe(ex.getMessage()));
            System.exit(3);
        }
    }

    static int runInteractive(ApplicationContext context) throws Exception {
        Console console = System.console();
        if (console != null) {
            return runConsole(context, console);
        }
        System.out.println("No secure console detected; using Swing password dialogs.");
        AtomicReference<Integer> result = new AtomicReference<>(3);
        SwingUtilities.invokeAndWait(() -> {
            FlatLightLaf.setup();
            UiTheme.applyFlatLafDefaults();
            result.set(runSwing(context));
        });
        return result.get();
    }

    private static int runConsole(ApplicationContext context, Console console) {
        console.printf("%nType YES to confirm first-administrator creation: ");
        String confirm = console.readLine();
        if (confirm == null || !"YES".equals(confirm.trim())) {
            console.printf("Aborted.%n");
            return 1;
        }
        console.printf("Username: ");
        String username = console.readLine();
        console.printf("Display name: ");
        String displayName = console.readLine();
        char[] password = console.readPassword("Password (min 15 chars, not trimmed): ");
        char[] confirmPassword = console.readPassword("Confirm password: ");
        try {
            AdminBootstrapService.BootstrapResult created = context.getAdminBootstrapService()
                    .bootstrapFirstAdministrator(username, displayName, password, confirmPassword, true);
            console.printf("SUCCESS: created administrator id=%d username=%s%n",
                    created.userId(), created.username());
            console.printf("Expected users count after bootstrap: 1 (Phase 3 baseline total 688).%n");
            return 0;
        } catch (Exception ex) {
            console.printf("FAILED: %s%n", safe(ex.getMessage()));
            return 3;
        } finally {
            if (password != null) {
                Arrays.fill(password, '\0');
            }
            if (confirmPassword != null) {
                Arrays.fill(confirmPassword, '\0');
            }
        }
    }

    private static int runSwing(ApplicationContext context) {
        int confirm = JOptionPane.showConfirmDialog(
                null,
                "Create the FIRST SmartSlot administrator account now?\n"
                        + "This writes one row to smartslot_db.users.\n"
                        + "Only proceed with explicit authorization.",
                "Confirm Admin Bootstrap",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) {
            return 1;
        }

        JTextField username = new JTextField(20);
        JTextField displayName = new JTextField(20);
        JPasswordField password = new JPasswordField(20);
        JPasswordField confirmPassword = new JPasswordField(20);
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.add(new JLabel("Username"));
        form.add(username);
        form.add(new JLabel("Display name"));
        form.add(displayName);
        form.add(new JLabel("Password (min 15 characters)"));
        form.add(password);
        form.add(new JLabel("Confirm password"));
        form.add(confirmPassword);

        int ok = JOptionPane.showConfirmDialog(
                null, form, "Administrator details", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        char[] pw = password.getPassword();
        char[] pw2 = confirmPassword.getPassword();
        try {
            if (ok != JOptionPane.OK_OPTION) {
                return 1;
            }
            AdminBootstrapService.BootstrapResult created = context.getAdminBootstrapService()
                    .bootstrapFirstAdministrator(
                            username.getText(), displayName.getText(), pw, pw2, true);
            JOptionPane.showMessageDialog(
                    null,
                    "Administrator created.\nID=" + created.userId() + "\nUsername=" + created.username(),
                    "Bootstrap success",
                    JOptionPane.INFORMATION_MESSAGE);
            return 0;
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    null, safe(ex.getMessage()), "Bootstrap failed", JOptionPane.ERROR_MESSAGE);
            return 3;
        } finally {
            Arrays.fill(pw, '\0');
            Arrays.fill(pw2, '\0');
            password.setText("");
            confirmPassword.setText("");
        }
    }

    private static String safe(String message) {
        if (message == null) {
            return "(no message)";
        }
        return message.replaceAll("(?i)password\\s*=\\s*[^,&\\s]+", "password=***");
    }
}
