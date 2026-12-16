package com.wms.client.ui;

import com.wms.common.Bin;

import javax.swing.table.AbstractTableModel;
import java.util.List;
import java.util.Locale;

/** turns a list of bins into table rows. jtable asks this class what to draw in each cell */
class BinTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"Bin ID", "Location", "Floor", "Condition", "Full (%)"};

    private List<Bin> bins = List.of();

    void setBins(List<Bin> bins) {
        this.bins = List.copyOf(bins);
        fireTableDataChanged(); // tells the table to redraw
    }

    /** row number of the model, not of the sorted view */
    Bin binAt(int row) {
        return bins.get(row);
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

    // integer for floor and fill so sorting goes 5, 20, 100 and not "100", "20", "5"
    @Override
    public Class<?> getColumnClass(int column) {
        return column == 2 || column == 4 ? Integer.class : String.class;
    }

    @Override
    public Object getValueAt(int row, int column) {
        Bin bin = bins.get(row);
        return switch (column) {
            case 0 -> bin.id();
            case 1 -> bin.location();
            case 2 -> bin.floor();
            case 3 -> readable(bin.condition().name());
            case 4 -> bin.fillPercent();
            default -> throw new IllegalArgumentException("No column " + column);
        };
    }

    // GOOD -> Good
    private static String readable(String name) {
        return name.charAt(0) + name.substring(1).toLowerCase(Locale.ROOT);
    }
}
