package com.wms.client.ui;

import com.wms.client.ApiClient;
import com.wms.client.ApiException;
import com.wms.common.UserInfo;

import javax.swing.DefaultCellEditor;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.TableCellRenderer;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** "permissions" screen of staff: every user with their role, pick a new role and press change role */
public class PermissionsPanel extends JPanel {

    // role names as the server knows them
    private static final String[] ROLES = {"USER", "COLLECTOR", "STAFF"};

    private final ApiClient api;
    private final UserTableModel model = new UserTableModel();
    private final JTable table = new JTable(model);
    private final JTextArea statusArea = Ui.statusArea();
    private final JButton changeButton = Ui.primaryButton("Change role");
    private String ownLogin = "";

    public PermissionsPanel(ApiClient api) {
        this.api = api;
        setOpaque(false);
        setLayout(new BorderLayout(0, 8));

        JLabel title = new JLabel("Permissions:", SwingConstants.CENTER);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));

        table.setRowHeight(22);
        table.getTableHeader().setReorderingAllowed(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        DefaultTableCellRenderer centered = new DefaultTableCellRenderer();
        centered.setHorizontalAlignment(SwingConstants.CENTER);
        table.setDefaultRenderer(String.class, centered);
        // click on a role opens a dropdown, like in the prototype. only known roles can be picked
        table.getColumnModel().getColumn(UserTableModel.ROLE_COLUMN)
                .setCellEditor(new DefaultCellEditor(new JComboBox<>(ROLES)));
        table.getColumnModel().getColumn(UserTableModel.ROLE_COLUMN)
                .setCellRenderer(roleRenderer(centered));

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        bottom.setOpaque(false);
        bottom.add(changeButton);
        bottom.add(statusArea);

        add(title, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        changeButton.addActionListener(e -> changeSelected());
    }

    /** called when the screen opens. own login is needed to lock the own row */
    public void open(String ownLogin) {
        this.ownLogin = ownLogin;
        load("");
    }

    /** asks the server for users. doneMessage is shown after loading, e.g. after a role change */
    private void load(String doneMessage) {
        changeButton.setEnabled(false);
        Ui.showInfo(statusArea, "Loading...");

        // network call in a background thread so the window does not freeze
        new SwingWorker<List<UserInfo>, Void>() {
            @Override
            protected List<UserInfo> doInBackground() throws Exception {
                return api.getUsers();
            }

            @Override
            protected void done() {
                try {
                    model.setUsers(get(), ownLogin);
                    if (doneMessage.isEmpty()) {
                        Ui.showInfo(statusArea, "Pick a new role in the Role column, then press Change role.");
                    } else {
                        Ui.showSuccess(statusArea, doneMessage);
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    Ui.showError(statusArea, "Loading was interrupted.");
                } catch (ExecutionException ex) {
                    Ui.showError(statusArea, errorText(ex));
                } finally {
                    changeButton.setEnabled(true);
                }
            }
        }.execute();
    }

    private void changeSelected() {
        // dropdown can still be open: save what is picked in it first
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
        int row = table.getSelectedRow();
        if (row < 0) {
            Ui.showError(statusArea, "Select a user in the table first.");
            return;
        }
        if (model.isOwn(row)) {
            Ui.showError(statusArea, "You cannot change your own role.");
            return;
        }
        UserInfo user = model.userAt(row);
        String role = model.pickedRole(row);
        if (role.equals(user.role())) {
            Ui.showError(statusArea, "Pick a new role for " + user.login() + " first.");
            return;
        }

        changeButton.setEnabled(false);
        Ui.showInfo(statusArea, "Saving...");
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return api.changeRole(user.login(), role);
            }

            @Override
            protected void done() {
                try {
                    load(get()); // reload so the table matches the server
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    Ui.showError(statusArea, "Saving was interrupted.");
                    changeButton.setEnabled(true);
                } catch (ExecutionException ex) {
                    Ui.showError(statusArea, errorText(ex));
                    changeButton.setEnabled(true);
                }
            }
        }.execute();
    }

    /** called on logout so the next user doesnt see old data */
    public void clear() {
        if (table.isEditing()) {
            table.getCellEditor().cancelCellEditing();
        }
        model.setUsers(List.of(), "");
        statusArea.setText("");
    }

    // rows that can be changed are drawn as a dropdown, so it is clear where to click.
    // own row stays plain text
    private TableCellRenderer roleRenderer(DefaultTableCellRenderer plain) {
        JComboBox<String> box = new JComboBox<>(ROLES);
        return (table, value, isSelected, hasFocus, row, column) -> {
            if (!table.isCellEditable(row, column)) {
                return plain.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            }
            box.setSelectedItem(value);
            return box;
        };
    }

    // ApiException = server answered with an error, anything else = no connection
    private static String errorText(ExecutionException ex) {
        if (ex.getCause() instanceof ApiException apiError) {
            return apiError.getMessage();
        }
        return "Cannot reach the server. Is it running?";
    }
}
