package com.smartslot.ui.auth;

import com.smartslot.config.AppConfig;
import com.smartslot.config.DatabaseConnectionSettings;
import com.smartslot.config.LocalDatabaseConfigRepository;
import com.smartslot.config.SecureCredentialStore;
import com.smartslot.db.DatabaseConnectionMessages;
import com.smartslot.db.DatabaseStartupVerifier;
import com.smartslot.db.JdbcFailureDiagnostics;
import com.smartslot.security.PasswordHasher;
import com.smartslot.ui.components.FormField;
import com.smartslot.ui.components.PasswordFieldPanel;
import com.smartslot.ui.components.PrimaryButton;
import com.smartslot.ui.components.SecondaryButton;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * One-time / recovery database connection setup. All JDBC work runs off the EDT.
 */
public final class DatabaseSetupDialog extends JDialog {

    public record SetupResult(boolean saved, AppConfig config) {
    }

    private final LocalDatabaseConfigRepository repository;
    private final JTextField hostField = new JTextField(DatabaseConnectionSettings.DEFAULT_HOST, 24);
    private final JSpinner portSpinner = new JSpinner(
            new SpinnerNumberModel(DatabaseConnectionSettings.DEFAULT_PORT, 1, 65535, 1));
    private final JTextField databaseField = new JTextField(DatabaseConnectionSettings.DEFAULT_DATABASE, 24);
    private final JTextField usernameField = new JTextField(DatabaseConnectionSettings.DEFAULT_USERNAME, 24);
    private final PasswordFieldPanel passwordPanel = new PasswordFieldPanel(24);
    private final JCheckBox rememberCheck = new JCheckBox("Remember configuration (Windows DPAPI)");
    private final JLabel statusLabel = new JLabel(" ");
    private final PrimaryButton testButton = new PrimaryButton("Test connection");
    private final PrimaryButton saveButton = new PrimaryButton("Save configuration");
    private final SecondaryButton retryButton = new SecondaryButton("Retry connection");
    private final SecondaryButton cancelButton = new SecondaryButton("Cancel");

    private final AtomicReference<AppConfig> lastSuccessfulConfig = new AtomicReference<>();
    private volatile boolean busy;
    private SetupResult result = new SetupResult(false, null);

    public DatabaseSetupDialog(JFrame owner, LocalDatabaseConfigRepository repository) {
        super(owner, AppConfig.APP_NAME + " — Database settings", true);
        this.repository = Objects.requireNonNull(repository, "repository");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(520, 520));
        setLocationRelativeTo(owner);

        databaseField.setEditable(false);
        databaseField.setToolTipText("SmartSlot requires the approved database name smartslot_db.");

        boolean secureAvailable = repository.secureStoreAvailable();
        rememberCheck.setSelected(secureAvailable);
        rememberCheck.setEnabled(secureAvailable);
        if (!secureAvailable) {
            rememberCheck.setText("Remember configuration (unavailable — secure store not ready)");
            saveButton.setEnabled(false);
            saveButton.setToolTipText("Secure credential storage is required to save passwords.");
        }

        statusLabel.setFont(UiTheme.font(12, Font.PLAIN));
        statusLabel.setForeground(UiTheme.TEXT_SECONDARY);

        prefillFromLocalStore();
        setContentPane(buildContent());
        wireActions();
        pack();
    }

    public SetupResult showModal() {
        setVisible(true);
        return result;
    }

    private void prefillFromLocalStore() {
        repository.load().ifPresent(persisted -> {
            DatabaseConnectionSettings settings = persisted.settings();
            hostField.setText(settings.host());
            portSpinner.setValue(settings.port());
            databaseField.setText(settings.database());
            usernameField.setText(settings.username());
            // Never pre-fill the password field from recovered secrets into the UI buffer long-term;
            // leave blank and require re-entry when updating, unless already complete via env.
        });
    }

    private JPanel buildContent() {
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBorder(new EmptyBorder(20, 24, 20, 24));
        root.setBackground(UiTheme.CARD_BG);

        JLabel title = new JLabel("Database connection");
        title.setFont(UiTheme.font(20, Font.BOLD));
        title.setForeground(UiTheme.TEXT_PRIMARY);

        JLabel subtitle = new JLabel(
                "<html><body style='width:420px'>Configure the SmartSlot MySQL connection. "
                        + "Passwords are stored with "
                        + repository.credentialStore().mechanismDescription()
                        + " when Remember is enabled. Environment variables still override local settings.</body></html>");
        subtitle.setFont(UiTheme.font(12, Font.PLAIN));
        subtitle.setForeground(UiTheme.TEXT_SECONDARY);

        JPanel header = new JPanel(new BorderLayout(0, 8));
        header.setOpaque(false);
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.CENTER);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(0, 0, 10, 0);

        int row = 0;
        c.gridy = row++;
        form.add(new FormField("Host", hostField, false), c);
        c.gridy = row++;
        form.add(new FormField("Port", portSpinner, false), c);
        c.gridy = row++;
        form.add(new FormField("Database", databaseField, false), c);
        c.gridy = row++;
        form.add(new FormField("Username", usernameField, false), c);
        c.gridy = row++;
        form.add(new FormField("Password", passwordPanel, false), c);
        c.gridy = row++;
        form.add(rememberCheck, c);

        JPanel buttons = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancelButton);
        buttons.add(retryButton);
        buttons.add(testButton);
        buttons.add(saveButton);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(statusLabel, BorderLayout.CENTER);
        south.add(buttons, BorderLayout.SOUTH);

        root.add(header, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);
        root.add(south, BorderLayout.SOUTH);
        return root;
    }

    private void wireActions() {
        cancelButton.addActionListener(e -> {
            result = new SetupResult(false, null);
            dispose();
        });
        testButton.addActionListener(e -> runConnectionAttempt(false));
        retryButton.addActionListener(e -> runConnectionAttempt(false));
        saveButton.addActionListener(e -> runConnectionAttempt(true));
    }

    private void runConnectionAttempt(boolean saveAfterSuccess) {
        if (busy) {
            return;
        }
        DatabaseConnectionSettings settings;
        try {
            settings = readSettings();
        } catch (IllegalArgumentException ex) {
            setStatus(ex.getMessage(), true);
            return;
        }
        char[] password = passwordPanel.getPassword();
        if (password.length == 0) {
            PasswordHasher.clear(password);
            setStatus("Enter the database password.", true);
            return;
        }
        if (saveAfterSuccess && rememberCheck.isSelected() && !repository.secureStoreAvailable()) {
            PasswordHasher.clear(password);
            setStatus("Secure credential storage is unavailable; cannot save the password.", true);
            return;
        }

        setBusy(true);
        setStatus(saveAfterSuccess ? "Testing and saving…" : "Testing connection…", false);
        char[] passwordCopy = Arrays.copyOf(password, password.length);
        PasswordHasher.clear(password);

        DatabaseConnectionSettings finalSettings = settings;
        SwingWorker<DatabaseStartupVerifier.StartupVerificationResult, Void> worker = new SwingWorker<>() {
            @Override
            protected DatabaseStartupVerifier.StartupVerificationResult doInBackground() {
                AppConfig candidate = finalSettings.toAppConfig(new String(passwordCopy));
                return DatabaseStartupVerifier.verify(candidate);
            }

            @Override
            protected void done() {
                try {
                    DatabaseStartupVerifier.StartupVerificationResult verification = get();
                    if (!verification.healthy()) {
                        String message = verification.userMessage();
                        if (verification.diagnostics() != null) {
                            message = DatabaseConnectionMessages.withDiagnostics(
                                    message, verification.diagnostics());
                        }
                        setStatus(message, true);
                        return;
                    }
                    AppConfig verified = finalSettings.toAppConfig(new String(passwordCopy));
                    lastSuccessfulConfig.set(verified);
                    if (saveAfterSuccess) {
                        if (!rememberCheck.isSelected()) {
                            setStatus("Connection succeeded. Enable Remember configuration to save securely.", false);
                            return;
                        }
                        try {
                            repository.save(finalSettings, passwordCopy);
                            if (!repository.settingsFileContainsNoPlaintextPassword()) {
                                setStatus("Refusing to keep settings that appear to contain a plaintext password.", true);
                                return;
                            }
                            result = new SetupResult(true, verified);
                            setStatus("Connection verified and configuration saved.", false);
                            dispose();
                            return;
                        } catch (SecureCredentialStore.CredentialStoreException | java.io.IOException ex) {
                            setStatus("Connection succeeded, but saving failed: " + safe(ex.getMessage()), true);
                            return;
                        }
                    }
                    setStatus(verification.userMessage(), false);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() == null ? ex : ex.getCause();
                    JdbcFailureDiagnostics.Report report = JdbcFailureDiagnostics.analyze(cause);
                    setStatus(DatabaseConnectionMessages.withDiagnostics(
                            DatabaseConnectionMessages.fromThrowable(cause), report), true);
                } finally {
                    Arrays.fill(passwordCopy, '\0');
                    setBusy(false);
                }
            }
        };
        worker.execute();
    }

    private DatabaseConnectionSettings readSettings() {
        String host = hostField.getText() == null ? "" : hostField.getText().trim();
        int port = ((Number) portSpinner.getValue()).intValue();
        String database = databaseField.getText() == null ? "" : databaseField.getText().trim();
        String username = usernameField.getText() == null ? "" : usernameField.getText().trim();
        if (!DatabaseConnectionSettings.DEFAULT_DATABASE.equals(database)) {
            throw new IllegalArgumentException(DatabaseConnectionMessages.DATABASE_NOT_FOUND);
        }
        DatabaseConnectionSettings settings = new DatabaseConnectionSettings(host, port, database, username);
        if (!settings.isValidShape()) {
            throw new IllegalArgumentException(DatabaseConnectionMessages.CONFIGURATION_INCOMPLETE);
        }
        return settings;
    }

    private void setBusy(boolean value) {
        busy = value;
        testButton.setEnabled(!value);
        retryButton.setEnabled(!value);
        saveButton.setEnabled(!value && repository.secureStoreAvailable());
        cancelButton.setEnabled(!value);
        hostField.setEnabled(!value);
        portSpinner.setEnabled(!value);
        usernameField.setEnabled(!value);
        passwordPanel.setEnabled(!value);
        rememberCheck.setEnabled(!value && repository.secureStoreAvailable());
    }

    private void setStatus(String message, boolean error) {
        statusLabel.setText("<html><body style='width:440px'>" + escape(message) + "</body></html>");
        statusLabel.setForeground(error ? UiTheme.ERROR : UiTheme.TEXT_SECONDARY);
    }

    private static String escape(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String safe(String message) {
        if (message == null || message.isBlank()) {
            return "unknown error";
        }
        return JdbcFailureDiagnostics.sanitize(message);
    }

    /**
     * Convenience for startup: show dialog on the EDT and return the saved config if any.
     */
    public static SetupResult showForStartup(LocalDatabaseConfigRepository repository) {
        AtomicReference<SetupResult> ref = new AtomicReference<>(new SetupResult(false, null));
        Runnable show = () -> {
            DatabaseSetupDialog dialog = new DatabaseSetupDialog(null, repository);
            ref.set(dialog.showModal());
        };
        if (SwingUtilities.isEventDispatchThread()) {
            show.run();
        } else {
            try {
                SwingUtilities.invokeAndWait(show);
            } catch (Exception ex) {
                throw new IllegalStateException("Unable to display database setup dialog.", ex);
            }
        }
        return ref.get();
    }
}
