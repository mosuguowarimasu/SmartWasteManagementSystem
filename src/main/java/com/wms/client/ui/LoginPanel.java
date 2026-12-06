package com.wms.client.ui;

import javax.swing.JButton;
import javax.swing.JPanel;
import java.awt.FlowLayout;
import java.awt.GridBagLayout;

/** Login screen. Only the Register button works for now; Login comes in a later feature. */

public class LoginPanel extends JPanel {

    public LoginPanel(Runnable onRegister) {
        setBackground(Ui.BACKGROUND);
        setLayout(new GridBagLayout());

        JButton loginButton = Ui.primaryButton("Login");
        loginButton.setEnabled(false);
        loginButton.setToolTipText("Login is not implemented yet");

        JButton registerButton = Ui.primaryButton("Register");
        registerButton.addActionListener(e -> onRegister.run());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttons.setOpaque(false);
        buttons.add(loginButton);
        buttons.add(registerButton);

        JPanel form = Ui.formColumn();
        Ui.addRow(form, Ui.banner("Smart Waste Management"), 0, false);
        Ui.addRow(form, Ui.fieldLabel("Login:"), 16, false);
        Ui.addRow(form, Ui.textField(), 2, false);
        Ui.addRow(form, Ui.fieldLabel("Password:"), 8, false);
        Ui.addRow(form, Ui.passwordField(), 2, false);
        Ui.addRow(form, buttons, 16, true);
        add(form);
    }
}
