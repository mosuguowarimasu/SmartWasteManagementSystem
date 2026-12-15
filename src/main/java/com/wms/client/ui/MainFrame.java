package com.wms.client.ui;

import com.wms.client.ApiClient;
import com.wms.client.LoginResult;

import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.CardLayout;

/** the application window. holds all screens and shows one of them at a time */

public class MainFrame extends JFrame {

    private static final String LOGIN = "login";
    private static final String REGISTER = "register";
    private static final String MENU = "menu";

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final LoginPanel loginPanel;
    private final MenuPanel menuPanel;

    public MainFrame(ApiClient api) {
        super("WMS Client");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        loginPanel = new LoginPanel(api, this::onLoggedIn, () -> showScreen(REGISTER));
        menuPanel = new MenuPanel(this::onLoggedOut);

        root.add(loginPanel, LOGIN);
        root.add(new RegisterPanel(api, () -> showScreen(LOGIN)), REGISTER);
        root.add(menuPanel, MENU);

        setContentPane(root);
        setSize(900, 520); // one size for all screens: the menu needs more room than the forms
        setLocationRelativeTo(null);
    }

    private void onLoggedIn(LoginResult result) {
        menuPanel.setUser(result.login());
        showScreen(MENU);
    }

    private void onLoggedOut() {
        loginPanel.reset();
        showScreen(LOGIN);
    }

    private void showScreen(String name) {
        cards.show(root, name);
    }
}