package com.smartslot.ui.auth;

import com.smartslot.config.AppConfig;
import com.smartslot.ui.components.FormField;
import com.smartslot.ui.components.LoadingPanel;
import com.smartslot.ui.components.PasswordFieldPanel;
import com.smartslot.ui.components.PrimaryButton;
import com.smartslot.ui.components.SecondaryButton;
import com.smartslot.ui.components.StatusIndicator;
import com.smartslot.ui.theme.UiTheme;

import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.Arrays;
import java.util.Objects;

/**
 * Split login window. Construct and mutate on the EDT.
 */
public final class LoginFrame extends JFrame {

  public interface LoginCallback {
    void onSuccess();

    void onFailure(String message);
  }

  public interface StatusCallback {
    void onResult(String message, boolean healthy);
  }

  public interface DatabaseSettingsCallback {
    void onClosed(boolean configurationChanged);
  }

  public interface LoginActions {
    void authenticate(String username, char[] password, LoginCallback callback);

    void checkDatabaseStatus(StatusCallback callback);

    default void openDatabaseSettings(DatabaseSettingsCallback callback) {
      callback.onClosed(false);
    }
  }

  private static final int FORM_WIDTH = 380;
  private static final int MESSAGE_AREA_HEIGHT = 48;
  private static final int FIELD_HEIGHT = 36;

  private final LoginActions actions;
  private final Runnable onExitApplication;
  private final JTextField usernameField;
  private final PasswordFieldPanel passwordPanel;
  private final PrimaryButton signInButton;
  private final SecondaryButton databaseSettingsButton;
  private final JLabel messageLabel;
  private final StatusIndicator dbStatus;
  private final JPanel formCard;
  private final CardLayout formLayout;
  private final LoadingPanel loadingPanel;
  private volatile boolean authenticating;

  public LoginFrame(LoginActions actions) {
    this(actions, null);
  }

  public LoginFrame(LoginActions actions, Runnable onExitApplication) {
    super(AppConfig.APP_NAME + " — Sign in");
    this.actions = Objects.requireNonNull(actions, "actions");
    this.onExitApplication = onExitApplication;

    setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
    constrainSize(1000, 650);
    setLocationRelativeTo(null);

    usernameField = new JTextField(24);
    usernameField.setFont(UiTheme.font(13, Font.PLAIN));
    usernameField.setPreferredSize(new Dimension(FORM_WIDTH, FIELD_HEIGHT));
    usernameField.setMinimumSize(new Dimension(180, FIELD_HEIGHT));

    passwordPanel = new PasswordFieldPanel(24);
    passwordPanel.setPreferredSize(new Dimension(FORM_WIDTH, FIELD_HEIGHT));
    passwordPanel.setMinimumSize(new Dimension(180, FIELD_HEIGHT));

    FormField userWrap = new FormField("Username", usernameField, false);
    FormField pwWrap = new FormField("Password", passwordPanel, false);

    signInButton = new PrimaryButton("Sign in");
    databaseSettingsButton = new SecondaryButton("Database settings…");
    messageLabel = new JLabel(" ");
    messageLabel.setFont(UiTheme.font(12, Font.PLAIN));
    messageLabel.setVerticalAlignment(JLabel.TOP);
    messageLabel.setPreferredSize(new Dimension(FORM_WIDTH, MESSAGE_AREA_HEIGHT));
    messageLabel.setMinimumSize(new Dimension(180, MESSAGE_AREA_HEIGHT));

    dbStatus = new StatusIndicator("Checking database…", StatusIndicator.State.UNKNOWN);
    loadingPanel = new LoadingPanel("Signing in…");

    formLayout = new CardLayout();
    formCard = new JPanel(formLayout);
    formCard.setOpaque(false);
    formCard.add(buildFormFields(userWrap, pwWrap), "form");
    formCard.add(loadingPanel, "loading");

    setContentPane(buildRoot(formCard));
    wireEvents();

    actions.checkDatabaseStatus(
        (message, healthy) ->
            SwingUtilities.invokeLater(() -> setDatabaseStatus(message, healthy)));
  }

  private JPanel buildRoot(JPanel centerCard) {
    JPanel root = new JPanel(new BorderLayout());
    root.add(buildBrandPanel(), BorderLayout.WEST);
    root.add(buildFormShell(centerCard), BorderLayout.CENTER);
    return root;
  }

  private JPanel buildBrandPanel() {
    JPanel brand = new JPanel(new BorderLayout());
    brand.setBackground(UiTheme.PRIMARY_NAVY);
    brand.setPreferredSize(new Dimension(400, 0));
    brand.setBorder(new EmptyBorder(48, 40, 48, 40));

    JLabel title = new JLabel(AppConfig.APP_NAME);
    title.setFont(UiTheme.font(32, Font.BOLD));
    title.setForeground(Color.WHITE);

    JLabel subtitle = new JLabel(AppConfig.APP_SUBTITLE);
    subtitle.setFont(UiTheme.font(14, Font.PLAIN));
    subtitle.setForeground(new Color(0xCB, 0xD5, 0xE1));

    JLabel tagline =
        new JLabel(
            "<html><body style='width:280px'>Plan smarter. Resolve conflicts. Schedule with confidence.</body></html>");
    tagline.setFont(UiTheme.font(15, Font.PLAIN));
    tagline.setForeground(new Color(0xE2, 0xE8, 0xF0));

    JPanel stack = new JPanel();
    stack.setLayout(new javax.swing.BoxLayout(stack, javax.swing.BoxLayout.Y_AXIS));
    stack.setOpaque(false);
    title.setAlignmentX(LEFT_ALIGNMENT);
    subtitle.setAlignmentX(LEFT_ALIGNMENT);
    tagline.setAlignmentX(LEFT_ALIGNMENT);
    stack.add(title);
    stack.add(javax.swing.Box.createVerticalStrut(8));
    stack.add(subtitle);
    stack.add(javax.swing.Box.createVerticalStrut(16));
    stack.add(tagline);
    brand.add(stack, BorderLayout.NORTH);
    return brand;
  }

  private JPanel buildFormShell(JPanel centerCard) {
    JPanel form = new JPanel(new BorderLayout());
    form.setBackground(UiTheme.CARD_BG);
    form.setBorder(new EmptyBorder(40, 48, 32, 48));

    JPanel south = new JPanel(new BorderLayout());
    south.setOpaque(false);
    south.setBorder(new EmptyBorder(24, 0, 0, 0));

    JLabel version = new JLabel("Version " + AppConfig.APP_VERSION);
    version.setFont(UiTheme.font(11, Font.PLAIN));
    version.setForeground(UiTheme.TEXT_SECONDARY);

    south.add(dbStatus, BorderLayout.WEST);
    south.add(version, BorderLayout.EAST);

    JPanel centerWrap = new JPanel(new GridBagLayout());
    centerWrap.setOpaque(false);
    GridBagConstraints wrapConstraints = new GridBagConstraints();
    wrapConstraints.gridx = 0;
    wrapConstraints.gridy = 0;
    wrapConstraints.weightx = 1;
    wrapConstraints.weighty = 1;
    wrapConstraints.fill = GridBagConstraints.NONE;
    wrapConstraints.anchor = GridBagConstraints.CENTER;
    centerCard.setMaximumSize(new Dimension(FORM_WIDTH + 24, Integer.MAX_VALUE));
    centerWrap.add(centerCard, wrapConstraints);

    form.add(centerWrap, BorderLayout.CENTER);
    form.add(south, BorderLayout.SOUTH);
    return form;
  }

  private JPanel buildFormFields(FormField userWrap, FormField pwWrap) {
    JPanel fields = new JPanel(new GridBagLayout());
    fields.setOpaque(false);
    fields.setPreferredSize(null);

    JLabel welcome = new JLabel("Welcome");
    welcome.setFont(UiTheme.font(26, Font.BOLD));
    welcome.setForeground(UiTheme.TEXT_PRIMARY);

    GridBagConstraints c = new GridBagConstraints();
    c.gridx = 0;
    c.gridy = 0;
    c.weightx = 1;
    c.fill = GridBagConstraints.HORIZONTAL;
    c.anchor = GridBagConstraints.NORTHWEST;
    c.insets = new Insets(0, 0, 16, 0);
    fields.add(welcome, c);

    c.gridy++;
    c.insets = new Insets(0, 0, 12, 0);
    fields.add(userWrap, c);

    c.gridy++;
    c.insets = new Insets(0, 0, 16, 0);
    fields.add(pwWrap, c);

    c.gridy++;
    c.insets = new Insets(0, 0, 8, 0);
    fields.add(signInButton, c);

    c.gridy++;
    c.insets = new Insets(0, 0, 10, 0);
    fields.add(databaseSettingsButton, c);

    c.gridy++;
    c.weighty = 0;
    c.fill = GridBagConstraints.BOTH;
    c.insets = new Insets(0, 0, 0, 0);
    fields.add(messageLabel, c);
    return fields;
  }

  private void wireEvents() {
    signInButton.addActionListener(e -> submitLogin());
    databaseSettingsButton.addActionListener(e -> openDatabaseSettings());
    KeyAdapter enterKey =
        new KeyAdapter() {
          @Override
          public void keyPressed(KeyEvent e) {
            if (e.getKeyCode() == KeyEvent.VK_ENTER) {
              submitLogin();
            }
          }
        };
    usernameField.addKeyListener(enterKey);
    passwordPanel.getPasswordField().addKeyListener(enterKey);
    addWindowListener(
        new WindowAdapter() {
          @Override
          public void windowClosing(WindowEvent e) {
            if (onExitApplication != null) {
              onExitApplication.run();
            } else {
              dispose();
              System.exit(0);
            }
          }
        });
  }

  private void submitLogin() {
    if (authenticating) {
      return;
    }
    String username = usernameField.getText().trim();
    if (username.isEmpty()) {
      showMessage("Enter your username.", true);
      focusUsername();
      return;
    }
    char[] password = passwordPanel.getPassword();
    if (password.length == 0) {
      Arrays.fill(password, '\0');
      showMessage("Enter your password.", true);
      return;
    }
    showMessage(" ", false);
    setAuthenticating(true);
    actions.authenticate(
        username,
        password,
        new LoginCallback() {
          @Override
          public void onSuccess() {
            Arrays.fill(password, '\0');
            SwingUtilities.invokeLater(
                () -> {
                  setAuthenticating(false);
                  setVisible(false);
                  dispose();
                });
          }

          @Override
          public void onFailure(String message) {
            Arrays.fill(password, '\0');
            SwingUtilities.invokeLater(
                () -> {
                  setAuthenticating(false);
                  clearPassword();
                  showMessage(message, true);
                  passwordPanel.getPasswordField().requestFocusInWindow();
                });
          }
        });
  }

  public void showMessage(String message, boolean error) {
    String text = message == null || message.isBlank() ? " " : message.trim();
    if (error && text.length() > 42) {
      messageLabel.setText(
          "<html><body style='width:340px;color:#B91C1C'>" + escapeHtml(text) + "</body></html>");
    } else {
      messageLabel.setText(text);
    }
    messageLabel.setForeground(error ? UiTheme.ERROR : UiTheme.TEXT_SECONDARY);
    messageLabel.revalidate();
    messageLabel.repaint();
  }

  public void setAuthenticating(boolean authenticating) {
    this.authenticating = authenticating;
    signInButton.setEnabled(!authenticating);
    databaseSettingsButton.setEnabled(!authenticating);
    usernameField.setEnabled(!authenticating);
    passwordPanel.setEnabled(!authenticating);
    if (authenticating) {
      loadingPanel.start();
      formLayout.show(formCard, "loading");
    } else {
      loadingPanel.stop();
      formLayout.show(formCard, "form");
    }
  }

  private void openDatabaseSettings() {
    if (authenticating) {
      return;
    }
    actions.openDatabaseSettings(
        changed ->
            SwingUtilities.invokeLater(
                () -> {
                  if (changed) {
                    showMessage("Database configuration updated.", false);
                    refreshDatabaseStatus();
                  }
                }));
  }

  public void setDatabaseStatus(String message, boolean healthy) {
    dbStatus.setText(message);
    StatusIndicator.State state;
    if (healthy) {
      state = StatusIndicator.State.OK;
    } else if (message != null && message.toLowerCase().contains("check")) {
      state = StatusIndicator.State.UNKNOWN;
    } else {
      state = StatusIndicator.State.WARN;
    }
    dbStatus.setState(state);
  }

  public void clearPassword() {
    passwordPanel.clearPassword();
  }

  public void focusUsername() {
    usernameField.requestFocusInWindow();
    usernameField.selectAll();
  }

  public void refreshDatabaseStatus() {
    actions.checkDatabaseStatus(
        (message, healthy) ->
            SwingUtilities.invokeLater(() -> setDatabaseStatus(message, healthy)));
  }

  private void constrainSize(int width, int height) {
    Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
    int w = Math.min(width, screen.width - 48);
    int h = Math.min(height, screen.height - 80);
    setMinimumSize(new Dimension(Math.min(720, w), Math.min(520, h)));
    setSize(w, h);
  }

  private static String escapeHtml(String text) {
    return text.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;");
  }
}
