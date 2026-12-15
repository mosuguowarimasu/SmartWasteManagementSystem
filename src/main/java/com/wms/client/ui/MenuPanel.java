package com.wms.client.ui;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Font;

/** Main screen of a logged-in user: menu on the left, welcome text on the right. */
public class MenuPanel extends JPanel {

    private final JLabel welcomeLabel = new JLabel();

    public MenuPanel(Runnable onLogout) {
        setBackground(Ui.BACKGROUND);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(16, 16, 16, 16));

        // Features are not implemented yet, so these buttons are visible but disabled.
        JButton reportButton = disabledFeature("Report bin");
        JButton nearestButton = disabledFeature("Nearest bin");
        JButton tipsButton = disabledFeature("Tips");
        JButton logoutButton = Ui.neutralButton("Log out");

        JPanel menu = Ui.formColumn();
        Ui.addRow(menu, Ui.banner("Smart Waste Management"), 0, false);
        Ui.addRow(menu, reportButton, 24, false);
        Ui.addRow(menu, nearestButton, 12, false);
        Ui.addRow(menu, tipsButton, 12, false);
        Ui.addRow(menu, logoutButton, 60, true);

        welcomeLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        // text comes from the server. by default a JLabel renders text starting with
        // "<html>" as HTML; this property switches that off so it is always shown as plain text.
        welcomeLabel.putClientProperty("html.disable", Boolean.TRUE);
        welcomeLabel.setBorder(new EmptyBorder(8, 32, 0, 0));
        welcomeLabel.setVerticalAlignment(JLabel.TOP);

        JPanel menuWrapper = new JPanel(new BorderLayout());
        menuWrapper.setOpaque(false);
        menuWrapper.add(menu, BorderLayout.NORTH); // keeps the menu at the top-left

        add(menuWrapper, BorderLayout.WEST);
        add(welcomeLabel, BorderLayout.CENTER);

        logoutButton.addActionListener(e -> onLogout.run());
    }

    public void setUser(String login) {
        welcomeLabel.setText("Welcome, " + login);
    }

    private static JButton disabledFeature(String text) {
        JButton button = Ui.primaryButton(text);
        button.setEnabled(false);
        button.setToolTipText("Not implemented yet");
        return button;
    }
}
