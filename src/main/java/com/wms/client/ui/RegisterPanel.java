package com.wms.client.ui;

import com.wms.client.ApiClient;
import com.wms.client.ApiResult;
import com.wms.client.RegistrationValidator;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.GridBagLayout;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.ExecutionException;


public class RegisterPanel extends JPanel {

    private final ApiClient api;
    private final JTextField loginField = Ui.textField();
    private final JPasswordField passwordField = Ui.passwordField();
    private final JPasswordField confirmField = Ui.passwordField();
    private final JTextArea statusArea = Ui.statusArea();
    private final JButton registerButton = Ui.primaryButton("Register");

    public RegisterPanel(ApiClient api, Runnable onBackToLogin) {
        this.api = api;

        setBackground(Ui.BACKGROUND);
        setLayout(new GridBagLayout());

        JPanel form = Ui.formColumn();
        Ui.addRow(form, Ui.banner("Smart Waste Management"), 0, false);
        Ui.addRow(form, Ui.fieldLabel("Login:"), 16, false);
        Ui.addRow(form, loginField, 2, false);
        Ui.addRow(form, Ui.fieldLabel("Password:"), 8, false);
        Ui.addRow(form, passwordField, 2, false);
        Ui.addRow(form, Ui.fieldLabel("Confirm password:"), 8, false);
        Ui.addRow(form, confirmField, 2, false);
        Ui.addRow(form, registerButton, 16, true);
        Ui.addRow(form, statusArea, 8, false);

        JButton backButton = Ui.linkButton("Back to login");
        Ui.addRow(form, backButton, 0, true);
        add(form);

        registerButton.addActionListener(e -> onRegister());
        backButton.addActionListener(e -> onBackToLogin.run());
        confirmField.addActionListener(e -> onRegister());
    }

    private void onRegister() {
        if (!registerButton.isEnabled()) {
            return;
        }

        String login = loginField.getText().trim();
        String password = readAndWipe(passwordField);
        String confirmation = readAndWipe(confirmField);

        Optional<String> formError = RegistrationValidator.validate(login, password, confirmation);
        if (formError.isPresent()) {
            Ui.showError(statusArea, formError.get());
            return;
        }

        registerButton.setEnabled(false);
        Ui.showInfo(statusArea, "Registering...");

        // The network call can take seconds. Done on the Swing thread it would freeze the
        // window, so it runs in a background thread and the result comes back to the Swing thread.
        new SwingWorker<ApiResult, Void>() {
            @Override
            protected ApiResult doInBackground() throws Exception {
                return api.register(login, password);
            }

            @Override
            protected void done() {
                try {
                    ApiResult result = get();
                    if (result.isSuccess()) {
                        Ui.showSuccess(statusArea, result.message() + " You can go back to login.");
                        loginField.setText("");
                    } else {
                        Ui.showError(statusArea, result.message());
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    Ui.showError(statusArea, "Registration was interrupted.");
                } catch (ExecutionException ex) {
                    // doInBackground threw: almost always "server not reachable"
                    Ui.showError(statusArea, "Cannot reach the server. Is it running?");
                } finally {
                    registerButton.setEnabled(true);
                }
            }
        }.execute();
    }

    private static String readAndWipe(JPasswordField field) {
        char[] chars = field.getPassword();
        String text = new String(chars);
        Arrays.fill(chars, '\0');
        field.setText("");
        return text;
    }
}
