package com.wms.client.ui;

import com.wms.common.Bin;

import javax.swing.table.AbstractTableModel;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** rows of the optimal route screen, like the prototype plus floor and condition. done is a checkbox */
class RouteTableModel extends AbstractTableModel {

    // condition shows why a bin that is not full is in the route (damaged or missing)
    private static final String[] COLUMNS = {"Bin ID", "Location", "Floor", "Full (%)", "Condition", "Done"};
    private static final int DONE_COLUMN = 5;

    private List<Bin> bins = List.of();
    private final Set<String> done = new HashSet<>();
    // panel sends the request, the box is ticked only after the server said ok
    private final Consumer<Bin> onTick;

    RouteTableModel(Consumer<Bin> onTick) {
        this.onTick = onTick;
    }

    void setBins(List<Bin> bins) {
        this.bins = List.copyOf(bins);
        done.clear();
        fireTableDataChanged();
    }

    void markDone(String id) {
        done.add(id);
        fireTableDataChanged();
    }

    @Override
    public int getRowCount() {
        return bins.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    // boolean column is drawn as a checkbox by jtable
    @Override
    public Class<?> getColumnClass(int column) {
        return switch (column) {
            case 2, 3 -> Integer.class;
            case DONE_COLUMN -> Boolean.class;
            default -> String.class;
        };
    }

    // only an unticked box can be clicked, a done bin cant be undone
    @Override
    public boolean isCellEditable(int row, int column) {
        return column == DONE_COLUMN && !done.contains(bins.get(row).id());
    }

    @Override
    public void setValueAt(Object value, int row, int column) {
        if (column == DONE_COLUMN && Boolean.TRUE.equals(value)) {
            onTick.accept(bins.get(row));
        }
    }

    @Override
    public Object getValueAt(int row, int column) {
        Bin bin = bins.get(row);
        return switch (column) {
            case 0 -> bin.id();
            case 1 -> bin.location();
            case 2 -> bin.floor();
            case 3 -> bin.fillPercent();
            case 4 -> bin.condition().name();
            case DONE_COLUMN -> done.contains(bin.id());
            default -> throw new IllegalArgumentException("No column " + column);
        };
    }
}
