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

/** "find optimal route" screen of a collector: bins to empty in visiting order, tick done after each one */
public class OptimalRoutePanel extends JPanel {

    private final ApiClient api;
    private final RouteTableModel model = new RouteTableModel(this::markEmptied);
    private final JTable table = new JTable(model);
    private final JTextArea statusArea = Ui.statusArea();
    private final JButton refreshButton = Ui.primaryButton("Refresh");

    public OptimalRoutePanel(ApiClient api) {
        this.api = api;
        setOpaque(false);
        setLayout(new BorderLayout(0, 8));

        JLabel title = new JLabel("Optimal route:", SwingConstants.CENTER);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));

        // no sorting: the order is the route. same look as the other bin tables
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

    /** asks the server for a fresh route. called when the screen opens and by the refresh button */
    public void refresh() {
        if (!refreshButton.isEnabled()) {
            return; // already loading
        }
        setBusy(true);
        Ui.showInfo(statusArea, "Loading...");

        // network call in a background thread so the window does not freeze
        new SwingWorker<List<Bin>, Void>() {
            @Override
            protected List<Bin> doInBackground() throws Exception {
                return api.getRoute();
            }

            @Override
            protected void done() {
                try {
                    List<Bin> bins = get();
                    model.setBins(bins);
                    Ui.showInfo(statusArea, bins.isEmpty()
                            ? "Nothing to collect right now."
                            : "Start at the stairs. Tick Done after emptying a bin.");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    Ui.showError(statusArea, "Loading was interrupted.");
                } catch (ExecutionException ex) {
                    showFailure(ex);
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    // called by the table when a done box is clicked
    private void markEmptied(Bin bin) {
        setBusy(true); // no second click while the first one is on its way
        Ui.showInfo(statusArea, "Saving...");

        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return api.emptyBin(bin.id());
            }

            @Override
            protected void done() {
                try {
                    String message = get();
                    model.markDone(bin.id()); // ticked only now, after the server saved it
                    Ui.showSuccess(statusArea, message);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    Ui.showError(statusArea, "Saving was interrupted.");
                } catch (ExecutionException ex) {
                    showFailure(ex); // box stays empty
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    // ApiException = server answered with an error, anything else = no connection
    private void showFailure(ExecutionException ex) {
        if (ex.getCause() instanceof ApiException apiError) {
            Ui.showError(statusArea, apiError.getMessage());
        } else {
            Ui.showError(statusArea, "Cannot reach the server. Is it running?");
        }
    }

    private void setBusy(boolean busy) {
        refreshButton.setEnabled(!busy);
        table.setEnabled(!busy);
    }

    /** called on logout so the next user doesnt see old data */
    public void clear() {
        model.setBins(List.of());
        statusArea.setText("");
    }
}
