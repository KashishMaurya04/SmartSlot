package com.smartslot.ui.auth;

import com.smartslot.config.AppConfig;
import com.smartslot.ui.components.FormField;
import com.smartslot.ui.components.LoadingPanel;
import com.smartslot.ui.components.PasswordFieldPanel;
import com.smartslot.ui.components.PrimaryButton;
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
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.Toolkit;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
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

  public interface LoginActions {
    void authenticate(String username, char[] password, LoginCallback callback);

    void checkDatabaseStatus(StatusCallback callback);
  }

  private final LoginActions actions;
  private final JTextField usernameField;
  private final PasswordFieldPanel passwordPanel;
  private final PrimaryButton signInButton;
  private final JLabel messageLabel;
  private final StatusIndicator dbStatus;
  private final JPanel formCard;
  private final CardLayout formLayout;
  private final LoadingPanel loadingPanel;
  private volatile boolean authenticating;

  public LoginFrame(LoginActions actions) {
    super(AppConfig.APP_NAME + " — Sign in");
    this.actions = Objects.requireNonNull(actions, "actions");

    setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
    constrainSize(1000, 650);
    setLocationRelativeTo(null);

    usernameField = new JTextField(24);
    usernameField.setFont(UiTheme.font(13, Font.PLAIN));

    passwordPanel = new PasswordFieldPanel(24);
    FormField userWrap = new FormField("Username", usernameField);
    FormField pwWrap = new FormField("Password", passwordPanel);

    signInButton = new PrimaryButton("Sign in");
    messageLabel = new JLabel(" ");
    messageLabel.setFont(UiTheme.font(12, Font.PLAIN));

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

    JPanel stack = new JPanel(new GridLayout(3, 1, 0, 12));
    stack.setOpaque(false);
    stack.add(title);
    stack.add(subtitle);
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

    form.add(centerCard, BorderLayout.CENTER);
    form.add(south, BorderLayout.SOUTH);
    return form;
  }

  private JPanel buildFormFields(FormField userWrap, FormField pwWrap) {
    JPanel fields = new JPanel(new GridBagLayout());
    fields.setOpaque(false);

    JLabel welcome = new JLabel("Welcome");
    welcome.setFont(UiTheme.font(26, Font.BOLD));
    welcome.setForeground(UiTheme.TEXT_PRIMARY);

    GridBagConstraints c = new GridBagConstraints();
    c.gridx = 0;
    c.gridy = 0;
    c.weightx = 1;
    c.fill = GridBagConstraints.HORIZONTAL;
    c.insets = new Insets(0, 0, 12, 0);
    fields.add(welcome, c);
    c.gridy++;
    fields.add(userWrap, c);
    c.gridy++;
    fields.add(pwWrap, c);
    c.gridy++;
    fields.add(signInButton, c);
    c.gridy++;
    fields.add(messageLabel, c);
    return fields;
  }

  private void wireEvents() {
    signInButton.addActionListener(e -> submitLogin());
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
                });
          }
        });
  }

  public void showMessage(String message, boolean error) {
    messageLabel.setText(message == null || message.isBlank() ? " " : message);
    messageLabel.setForeground(error ? UiTheme.ERROR : UiTheme.TEXT_SECONDARY);
  }

  public void setAuthenticating(boolean authenticating) {
    this.authenticating = authenticating;
    signInButton.setEnabled(!authenticating);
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
    setMinimumSize(new Dimension(Math.min(720, w), Math.min(480, h)));
    setSize(w, h);
  }
}