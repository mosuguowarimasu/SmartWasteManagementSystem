package com.wms.client.ui;

import com.wms.client.ApiClient;
import com.wms.client.ApiException;
import com.wms.common.Bin;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** "bins info" screen of a collector: table of all bins, sortable by clicking a column */
public class BinsInfoPanel extends JPanel {

    private final ApiClient api;
    private final BinTableModel model = new BinTableModel();
    private final JTextArea statusArea = Ui.statusArea();
    private final JButton refreshButton = Ui.primaryButton("Refresh");

    public BinsInfoPanel(ApiClient api) {
        this.api = api;
        setOpaque(false);
        setLayout(new BorderLayout(0, 8));

        JLabel title = new JLabel("All bins:", SwingConstants.CENTER);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));

        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true); // click on a header to sort
        table.setRowHeight(22);
        table.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer centered = new DefaultTableCellRenderer();
        centered.setHorizontalAlignment(SwingConstants.CENTER);
        table.setDefaultRenderer(String.class, centered);
        table.setDefaultRenderer(Integer.class, centered);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        bottom.setOpaque(false);
        bottom.add(refreshButton);
        bottom.add(statusArea);

        add(title, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        refreshButton.addActionListener(e -> refresh());
    }

    /** asks the server for bins again. called when the screen opens and by the refresh button */
    public void refresh() {
        if (!refreshButton.isEnabled()) {
            return; // already loading
        }
        refreshButton.setEnabled(false);
        Ui.showInfo(statusArea, "Loading...");

        // network call in a background thread so the window does not freeze
        new SwingWorker<List<Bin>, Void>() {
            @Override
            protected List<Bin> doInBackground() throws Exception {
                return api.getBins();
            }

            @Override
            protected void done() {
                try {
                    List<Bin> bins = get();
                    model.setBins(bins);
                    Ui.showInfo(statusArea, bins.isEmpty() ? "No bins yet." : "");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    Ui.showError(statusArea, "Loading was interrupted.");
                } catch (ExecutionException ex) {
                    // ApiException = server answered with an error, anything else = no connection
                    if (ex.getCause() instanceof ApiException apiError) {
                        Ui.showError(statusArea, apiError.getMessage());
                    } else {
                        Ui.showError(statusArea, "Cannot reach the server. Is it running?");
                    }
                } finally {
                    refreshButton.setEnabled(true);
                }
            }
        }.execute();
    }

    /** called on logout so the next user doesnt see old data */
    public void clear() {
        model.setBins(List.of());
        statusArea.setText("");
    }
}
