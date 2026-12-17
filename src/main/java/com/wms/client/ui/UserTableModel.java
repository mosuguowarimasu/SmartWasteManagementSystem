package com.wms.client.ui;

import com.wms.common.UserInfo;

import javax.swing.table.AbstractTableModel;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * rows of the permissions screen: login and role, like the prototype.
 * a role picked in the dropdown is only remembered here, it goes to the server on "change role"
 */
class UserTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"Login", "Role"};
    static final int ROLE_COLUMN = 1;

    private List<UserInfo> users = List.of();
    private final Map<String, String> picked = new HashMap<>(); // login -> role chosen in the dropdown
    private String ownLogin = "";

    void setUsers(List<UserInfo> users, String ownLogin) {
        this.users = List.copyOf(users);
        this.ownLogin = ownLogin;
        picked.clear();
        fireTableDataChanged();
    }

    UserInfo userAt(int row) {
        return users.get(row);
    }

    /** role from the dropdown, or the current role if nothing was picked */
    String pickedRole(int row) {
        UserInfo user = users.get(row);
        return picked.getOrDefault(user.login(), user.role());
    }

    boolean isOwn(int row) {
        return users.get(row).login().equalsIgnoreCase(ownLogin);
    }

    @Override
    public int getRowCount() {
        return users.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return String.class;
    }

    // own role cant be changed, so no dropdown in that row
    @Override
    public boolean isCellEditable(int row, int column) {
        return column == ROLE_COLUMN && !isOwn(row);
    }

    @Override
    public void setValueAt(Object value, int row, int column) {
        if (column == ROLE_COLUMN && value != null) {
            picked.put(users.get(row).login(), value.toString());
            fireTableCellUpdated(row, column);
        }
    }

    @Override
    public Object getValueAt(int row, int column) {
        return column == ROLE_COLUMN ? pickedRole(row) : users.get(row).login();
    }
}
