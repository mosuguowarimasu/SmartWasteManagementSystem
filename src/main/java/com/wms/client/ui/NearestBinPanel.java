package com.wms.client.ui;

import com.wms.client.ApiClient;
import com.wms.client.ApiException;
import com.wms.common.Bin;
import com.wms.common.LocationPoint;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** "nearest bin" screen for every role: pick where you are, get the 3 closest bins you can use */
public class NearestBinPanel extends JPanel {

    private final ApiClient api;
    private final BinTableModel model = new BinTableModel();
    // combo shows LocationPoint.toString(), that is the name
    private final JComboBox<LocationPoint> pointBox = new JComboBox<>(LocationPoint.ALL.toArray(new LocationPoint[0]));
    private final JButton findButton = Ui.primaryButton("Find");
    private final JTextArea statusArea = Ui.statusArea();

    public NearestBinPanel(ApiClient api) {
        this.api = api;
        setOpaque(false);
        setLayout(new BorderLayout(0, 8));

        JLabel title = new JLabel("Nearest available bins", SwingConstants.CENTER);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));

        pointBox.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        JPanel chooser = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        chooser.setOpaque(false);
        chooser.add(Ui.fieldLabel("I am at:"));
        chooser.add(pointBox);
        chooser.add(findButton);

        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(title, BorderLayout.NORTH);
        top.add(chooser, BorderLayout.CENTER);

        // no sorting here: the order from the server is the answer
        JTable table = Ui.binTable(model);
        table.setAutoCreateRowSorter(false);
        table.setRowSorter(null);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        bottom.setOpaque(false);
        bottom.add(statusArea);

        add(top, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        findButton.addActionListener(e -> find());
    }

    /** asks the server for bins near the chosen point */
    public void find() {
        LocationPoint point = (LocationPoint) pointBox.getSelectedItem();
        if (point == null || !findButton.isEnabled()) {
            return; // nothing chosen or already loading
        }
        findButton.setEnabled(false);
        Ui.showInfo(statusArea, "Loading...");

        // network call in a background thread so the window does not freeze
        new SwingWorker<List<Bin>, Void>() {
            @Override
            protected List<Bin> doInBackground() throws Exception {
                return api.getNearestBins(point.id());
            }

            @Override
            protected void done() {
                try {
                    List<Bin> bins = get();
                    model.setBins(bins);
                    Ui.showInfo(statusArea, bins.isEmpty()
                            ? "No bins can be used right now." : "Closest first.");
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
                    findButton.setEnabled(true);
                }
            }
        }.execute();
    }

    /** called on logout so the next user doesnt see old data */
    public void clear() {
        model.setBins(List.of());
        pointBox.setSelectedIndex(0);
        statusArea.setText("");
    }
}
