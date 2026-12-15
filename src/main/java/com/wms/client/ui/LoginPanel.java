package com.wms.client.ui;

import com.wms.client.ApiClient;
import com.wms.client.FormValidator;
import com.wms.client.LoginResult;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/** Login screen. */
public class LoginPanel extends JPanel {

    private final ApiClient api;
    private final Consumer<LoginResult> onLoggedIn;
    private final JTextField loginField = Ui.textField();
    private final JPasswordField passwordField = Ui.passwordField();
    private final JTextArea statusArea = Ui.statusArea();
    private final JButton loginButton = Ui.primaryButton("Login");

    public LoginPanel(ApiClient api, Consumer<LoginResult> onLoggedIn, Runnable onRegister) {
        this.api = api;
        this.onLoggedIn = onLoggedIn;

        setBackground(Ui.BACKGROUND);
        setLayout(new GridBagLayout());

        JButton registerButton = Ui.primaryButton("Register");

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttons.setOpaque(false);
        buttons.add(loginButton);
        buttons.add(registerButton);

        JPanel form = Ui.formColumn();
        Ui.addRow(form, Ui.banner("Smart Waste Management"), 0, false);
        Ui.addRow(form, Ui.fieldLabel("Login:"), 16, false);
        Ui.addRow(form, loginField, 2, false);
        Ui.addRow(form, Ui.fieldLabel("Password:"), 8, false);
        Ui.addRow(form, passwordField, 2, false);
        Ui.addRow(form, buttons, 16, true);
        Ui.addRow(form, statusArea, 8, false);
        add(form);

        loginButton.addActionListener(e -> onLogin());
        passwordField.addActionListener(e -> onLogin()); // Enter in the password field
        registerButton.addActionListener(e -> onRegister.run());
    }

    /** Called after logout so the next person does not see the previous login. */
    public void reset() {
        loginField.setText("");
        passwordField.setText("");
        statusArea.setText("");
    }

    private void onLogin() {
        if (!loginButton.isEnabled()) {
            return;
        }

        String login = loginField.getText().trim();
        String password = Ui.readAndWipe(passwordField);

        Optional<String> formError = FormValidator.validateLogin(login, password);
        if (formError.isPresent()) {
            Ui.showError(statusArea, formError.get());
            return;
        }

        loginButton.setEnabled(false);
        Ui.showInfo(statusArea, "Logging in...");

        // network call in a background thread so the window does not freeze
        new SwingWorker<LoginResult, Void>() {
            @Override
            protected LoginResult doInBackground() throws Exception {
                return api.login(login, password);
            }

            @Override
            protected void done() {
                try {
                    LoginResult result = get();
                    if (result.isSuccess()) {
                        reset();
                        onLoggedIn.accept(result);
                    } else {
                        Ui.showError(statusArea, result.message());
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    Ui.showError(statusArea, "Login was interrupted.");
                } catch (ExecutionException ex) {
                    Ui.showError(statusArea, "Cannot reach the server. Is it running?");
                } finally {
                    loginButton.setEnabled(true);
                }
            }
        }.execute();
    }
}
