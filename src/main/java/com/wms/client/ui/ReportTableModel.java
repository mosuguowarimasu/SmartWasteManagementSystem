package com.wms.client.ui;

import com.wms.common.Report;

import javax.swing.table.AbstractTableModel;
import java.util.List;
import java.util.Locale;

/** open reports as table rows for the report alerts screen */
class ReportTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {"Report", "Bin ID", "Problem", "Reported by", "Time"};

    private List<Report> reports = List.of();

    void setReports(List<Report> reports) {
        this.reports = List.copyOf(reports);
        fireTableDataChanged();
    }

    /** row number of the model, not of the sorted view */
    Report reportAt(int row) {
        return reports.get(row);
    }

    @Override
    public int getRowCount() {
        return reports.size();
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

    @Override
    public Object getValueAt(int row, int column) {
        Report report = reports.get(row);
        return switch (column) {
            case 0 -> report.id();
            case 1 -> report.binId();
            case 2 -> readable(report.type().name());
            case 3 -> report.reporter();
            case 4 -> report.created().replace('T', ' '); // 2026-12-17T10:15 -> 2026-12-17 10:15
            default -> throw new IllegalArgumentException("No column " + column);
        };
    }

    // OVERFLOW -> Overflow
    private static String readable(String name) {
        return name.charAt(0) + name.substring(1).toLowerCase(Locale.ROOT);
    }
}
