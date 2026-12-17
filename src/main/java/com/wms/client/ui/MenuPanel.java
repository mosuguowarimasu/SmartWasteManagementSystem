package com.wms.client.ui;

import com.wms.client.ApiClient;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Font;
import java.util.ArrayList;
import java.util.List;

/** main screen of a logged-in user: menu for their role on the left, chosen screen on the right */
public class MenuPanel extends JPanel {

    // role names as the server sends them
    private static final String COLLECTOR = "COLLECTOR";
    private static final String STAFF = "STAFF";

    private static final String EMPTY_SCREEN = "empty";
    private static final String BINS_INFO_SCREEN = "binsInfo";
    private static final String MANAGE_BINS_SCREEN = "manageBins";
    private static final String NEAREST_BIN_SCREEN = "nearestBin";
    private static final String ROUTE_SCREEN = "route";
    private static final String PERMISSIONS_SCREEN = "permissions";
    private static final String TIPS_SCREEN = "tips";
    private static final String REPORT_SCREEN = "report";
    private static final String ALERTS_SCREEN = "alerts";

    private final JLabel welcomeLabel = new JLabel();
    private final JPanel menu = Ui.formColumn();
    private final List<JButton> menuButtons = new ArrayList<>();
    private final JButton logoutButton = Ui.neutralButton("Log out");
    private final CardLayout screens = new CardLayout();
    private final JPanel screenArea = new JPanel(screens);
    private final BinsInfoPanel binsInfoPanel;
    private final ManageBinsPanel manageBinsPanel;
    private final NearestBinPanel nearestBinPanel;
    private final OptimalRoutePanel routePanel;
    private final PermissionsPanel permissionsPanel;
    private String login = "";
    private final RecyclingTipsPanel recyclingTipsPanel;
    private final ReportBinPanel reportBinPanel;
    private final ReportAlertsPanel reportAlertsPanel;

    public MenuPanel(ApiClient api, Runnable onLogout) {
        setBackground(Ui.BACKGROUND);
        setLayout(new BorderLayout());
        setBorder(new EmptyBorder(16, 16, 16, 16));

        welcomeLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        // text comes from the server. by default a JLabel renders text starting with
        // "<html>" as HTML; this property switches that off so it is always shown as plain text.
        welcomeLabel.putClientProperty("html.disable", Boolean.TRUE);
        welcomeLabel.setBorder(new EmptyBorder(8, 0, 8, 0));

        binsInfoPanel = new BinsInfoPanel(api);
        manageBinsPanel = new ManageBinsPanel(api);
        nearestBinPanel = new NearestBinPanel(api);
        routePanel = new OptimalRoutePanel(api);
        permissionsPanel = new PermissionsPanel(api);
        recyclingTipsPanel = new RecyclingTipsPanel();
        reportBinPanel = new ReportBinPanel(api);
        reportAlertsPanel = new ReportAlertsPanel(api);
        JPanel empty = new JPanel();
        empty.setOpaque(false);
        screenArea.setOpaque(false);
        screenArea.add(empty, EMPTY_SCREEN);
        screenArea.add(binsInfoPanel, BINS_INFO_SCREEN);
        screenArea.add(manageBinsPanel, MANAGE_BINS_SCREEN);
        screenArea.add(nearestBinPanel, NEAREST_BIN_SCREEN);
        screenArea.add(routePanel, ROUTE_SCREEN);
        screenArea.add(permissionsPanel, PERMISSIONS_SCREEN);
        screenArea.add(recyclingTipsPanel, TIPS_SCREEN);
        screenArea.add(reportBinPanel, REPORT_SCREEN);
        screenArea.add(reportAlertsPanel, ALERTS_SCREEN);

        JPanel right = new JPanel(new BorderLayout());
        right.setOpaque(false);
        right.setBorder(new EmptyBorder(0, 32, 0, 0));
        right.add(welcomeLabel, BorderLayout.NORTH);
        right.add(screenArea, BorderLayout.CENTER);

        JPanel menuWrapper = new JPanel(new BorderLayout());
        menuWrapper.setOpaque(false);
        menuWrapper.add(menu, BorderLayout.NORTH); // keeps the menu at the top-left

        add(menuWrapper, BorderLayout.WEST);
        add(right, BorderLayout.CENTER);

        logoutButton.addActionListener(e -> {
            binsInfoPanel.clear();
            manageBinsPanel.clear();
            nearestBinPanel.clear();
            routePanel.clear();
            permissionsPanel.clear();
            reportBinPanel.clear();
            reportAlertsPanel.clear();
            onLogout.run();
        });
    }

    public void setUser(String login, String role) {
        this.login = login;
        welcomeLabel.setText("Welcome, " + login + "!");
        buildMenu(role);
        screens.show(screenArea, EMPTY_SCREEN);
    }

    /** menu items per role, same as in the hi-fi prototypes */
    private void buildMenu(String role) {
        menu.removeAll();
        menuButtons.clear();
        Ui.addRow(menu, Ui.banner("Smart Waste Management"), 0, false);

        if (COLLECTOR.equals(role)) {
            JButton binsInfo = addItem("Bins info");
            binsInfo.addActionListener(e -> {
                select(binsInfo);
                screens.show(screenArea, BINS_INFO_SCREEN);
                binsInfoPanel.refresh();
            });
            JButton route = addItem("Find optimal route");
            route.addActionListener(e -> {
                select(route);
                screens.show(screenArea, ROUTE_SCREEN);
                routePanel.refresh(); // fill levels change, so always a fresh route
            });
        } else if (STAFF.equals(role)) {
            JButton manageBins = addItem("Manage bins");
            manageBins.addActionListener(e -> {
                select(manageBins);
                screens.show(screenArea, MANAGE_BINS_SCREEN);
                manageBinsPanel.open();
            });
            JButton alerts = addItem("Report alerts");
            alerts.addActionListener(e -> {
                select(alerts);
                screens.show(screenArea, ALERTS_SCREEN);
                reportAlertsPanel.open(); // reports come all the time, so always fresh
            });
            JButton permissions = addItem("Permissions");
            permissions.addActionListener(e -> {
                select(permissions);
                screens.show(screenArea, PERMISSIONS_SCREEN);
                permissionsPanel.open(login);
            });
        }
        // everyone has these
        JButton report = addItem("Report bin");
        report.addActionListener(e -> {
            select(report);
            screens.show(screenArea, REPORT_SCREEN);
            reportBinPanel.open();
        });
        JButton nearestBin = addItem("Nearest bin");
        nearestBin.addActionListener(e -> {
            select(nearestBin);
            screens.show(screenArea, NEAREST_BIN_SCREEN);
        });

        JButton tips = addItem("Tips");
        tips.addActionListener(e -> {
            select(tips);
            screens.show(screenArea, TIPS_SCREEN);
        });

        Ui.addRow(menu, logoutButton, 60, true);
        menu.revalidate(); // menu changed after the window was shown, so lay it out again
        menu.repaint();
    }

    private JButton addItem(String text) {
        JButton button = Ui.primaryButton(text);
        Ui.addRow(menu, button, menuButtons.isEmpty() ? 24 : 12, false);
        menuButtons.add(button);
        return button;
    }

    /** highlights the chosen item like in the prototype */
    private void select(JButton chosen) {
        for (JButton button : menuButtons) {
            button.setSelected(button == chosen);
        }
    }
}
