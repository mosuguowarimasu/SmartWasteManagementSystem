package com.wms.client.ui;

import com.wms.client.ApiClient;
import com.wms.client.ApiException;
import com.wms.common.Report;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import java.util.concurrent.ExecutionException;

/** "report alerts" screen of staff: open reports, select one and mark it fixed */
public class ReportAlertsPanel extends JPanel {

    private final ApiClient api;
    private final ReportTableModel model = new ReportTableModel();
    private final JTable table = new JTable(model);
    private final JTextArea descriptionArea = new JTextArea(4, 20);
    private final JTextArea status = Ui.statusArea();
    private final JButton fixedButton = Ui.primaryButton("Mark fixed");
    private final JButton refreshButton = Ui.primaryButton("Refresh");

    public ReportAlertsPanel(ApiClient api) {
        this.api = api;
        setOpaque(false);
        setLayout(new BorderLayout(0, 8));

        JLabel title = new JLabel("Report alerts:", SwingConstants.CENTER);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));

        table.setAutoCreateRowSorter(true);
        table.setRowHeight(22);
        table.getTableHeader().setReorderingAllowed(false);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        DefaultTableCellRenderer centered = new DefaultTableCellRenderer();
        centered.setHorizontalAlignment(SwingConstants.CENTER);
        // cells are jlabels, and a jlabel would draw text starting with "<html>" as html.
        // logins come from users, so switch that off like for the welcome label
        centered.putClientProperty("html.disable", Boolean.TRUE);
        table.setDefaultRenderer(String.class, centered);
        table.getSelectionModel().addListSelectionListener(e -> showDescription());

        // description can be long and have line breaks, so it gets its own box under the table
        descriptionArea.setEditable(false);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        JScrollPane descriptionScroll = new JScrollPane(descriptionArea);
        descriptionScroll.setBorder(new LineBorder(Color.BLACK, 1, true));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttons.setOpaque(false);
        buttons.add(fixedButton);
        buttons.add(refreshButton);

        JPanel south = new JPanel(new BorderLayout(0, 8));
        south.setOpaque(false);
        south.add(Ui.fieldLabel("Description:"), BorderLayout.NORTH);
        south.add(descriptionScroll, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        bottom.add(buttons, BorderLayout.NORTH);
        bottom.add(status, BorderLayout.CENTER);
        south.add(bottom, BorderLayout.SOUTH);

        add(title, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);

        fixedButton.addActionListener(e -> markFixed());
        refreshButton.addActionListener(e -> load(""));
    }

    /** called when the menu item is clicked */
    public void open() {
        load("");
    }

    /** called on logout so the next user doesnt see old data */
    public void clear() {
        model.setReports(List.of());
        descriptionArea.setText("");
        status.setText("");
    }

    /** loads open reports, then shows doneMessage (e.g. "report fixed") instead of "loading..." */
    private void load(String doneMessage) {
        setBusy(true);
        Ui.showInfo(status, "Loading...");
        new SwingWorker<List<Report>, Void>() {
            @Override
            protected List<Report> doInBackground() throws Exception {
                return api.getOpenReports();
            }

            @Override
            protected void done() {
                try {
                    List<Report> reports = get();
                    model.setReports(reports);
                    descriptionArea.setText("");
                    if (!doneMessage.isEmpty()) {
                        Ui.showSuccess(status, doneMessage);
                    } else {
                        Ui.showInfo(status, reports.isEmpty() ? "No open reports." : "");
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    Ui.showError(status, "Loading was interrupted.");
                } catch (ExecutionException ex) {
                    Ui.showError(status, errorText(ex));
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    private void markFixed() {
        Report report = selected();
        if (report == null) {
            Ui.showError(status, "Select a report in the table first.");
            return;
        }
        setBusy(true);
        Ui.showInfo(status, "Saving...");
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return api.resolveReport(report.id());
            }

            @Override
            protected void done() {
                try {
                    load(get()); // reload, the fixed report leaves the list
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    Ui.showError(status, "Saving was interrupted.");
                    setBusy(false);
                } catch (ExecutionException ex) {
                    Ui.showError(status, errorText(ex));
                    setBusy(false);
                }
            }
        }.execute();
    }

    private void showDescription() {
        Report report = selected();
        if (report == null) {
            descriptionArea.setText("");
        } else {
            // jtextarea shows text as it is, no html
            descriptionArea.setText(report.description().isEmpty() ? "(no description)" : report.description());
            descriptionArea.setCaretPosition(0);
        }
    }

    // table can be sorted, so turn the view row into the model row
    private Report selected() {
        int row = table.getSelectedRow();
        return row < 0 ? null : model.reportAt(table.convertRowIndexToModel(row));
    }

    private void setBusy(boolean busy) {
        fixedButton.setEnabled(!busy);
        refreshButton.setEnabled(!busy);
    }

    // ApiException = server answered with an error, anything else = no connection
    private static String errorText(ExecutionException ex) {
        if (ex.getCause() instanceof ApiException apiError) {
            return apiError.getMessage();
        }
        return "Cannot reach the server. Is it running?";
    }
}
