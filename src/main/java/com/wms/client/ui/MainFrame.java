package com.wms.client.ui;

import com.wms.client.ApiClient;

import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.CardLayout;

/** the application window. holds all screens and shows one of them at a time */

public class MainFrame extends JFrame {

    private static final String LOGIN = "login";
    private static final String REGISTER = "register";


    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);

    public MainFrame(ApiClient api) {
        super("WMS Client");
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        root.add(new LoginPanel(() -> showScreen(REGISTER)), LOGIN);
        root.add(new RegisterPanel(api, () -> showScreen(LOGIN)), REGISTER);

        setContentPane(root);
        setSize(480, 460);
        setLocationRelativeTo(null);
    }

    private void showScreen(String name) {
        cards.show(root, name);
    }
}
