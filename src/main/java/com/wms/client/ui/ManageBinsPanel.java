package com.wms.client.ui;

import com.wms.client.ApiClient;
import com.wms.client.ApiException;
import com.wms.client.FormValidator;
import com.wms.common.Bin;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

/** "manage bins" screen of staff: list of bins with delete, and a form to add a bin */
public class ManageBinsPanel extends JPanel {

    private static final String LIST_VIEW = "list";
    private static final String ADD_VIEW = "add";

    private final ApiClient api;
    private final CardLayout views = new CardLayout();

    // list view
    private final BinTableModel model = new BinTableModel();
    private final JTable table = Ui.binTable(model);
    private final JTextArea listStatus = Ui.statusArea();
    private final JButton openAddButton = Ui.primaryButton("Add bin");
    private final JButton deleteButton = Ui.primaryButton("Delete");
    private final JButton refreshButton = Ui.primaryButton("Refresh");

    // add view
    private final JTextField idField = Ui.textField();
    private final JTextField locationField = Ui.textField();
    private final JComboBox<Integer> floorBox = floorChoice();
    private final JTextField xField = Ui.textField();
    private final JTextField yField = Ui.textField();
    private final JTextArea formStatus = Ui.statusArea();
    private final JButton addButton = Ui.primaryButton("Add");
    private final JButton backButton = Ui.neutralButton("Back");

    public ManageBinsPanel(ApiClient api) {
        this.api = api;
        setOpaque(false);
        setLayout(views);
        add(buildListView(), LIST_VIEW);
        add(buildAddView(), ADD_VIEW);

        refreshButton.addActionListener(e -> load(""));
        deleteButton.addActionListener(e -> deleteSelected());
        openAddButton.addActionListener(e -> {
            formStatus.setText("");
            views.show(this, ADD_VIEW);
            idField.requestFocusInWindow();
        });
        addButton.addActionListener(e -> addBin());
        backButton.addActionListener(e -> open());
    }

    private JPanel buildListView() {
        JLabel title = new JLabel("Manage bins:", SwingConstants.CENTER);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttons.setOpaque(false);
        buttons.add(openAddButton);
        buttons.add(deleteButton);
        buttons.add(refreshButton);

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        bottom.add(buttons, BorderLayout.NORTH);
        bottom.add(listStatus, BorderLayout.CENTER);

        JPanel view = new JPanel(new BorderLayout(0, 8));
        view.setOpaque(false);
        view.add(title, BorderLayout.NORTH);
        view.add(new JScrollPane(table), BorderLayout.CENTER);
        view.add(bottom, BorderLayout.SOUTH);
        return view;
    }

    // same fields as the "add bin" prototype, plus floor, x and y for nearest bin and routes
    private JPanel buildAddView() {
        JLabel title = new JLabel("Add bin:", SwingConstants.CENTER);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));

        JPanel form = Ui.formColumn();
        Ui.addRow(form, title, 0, true);
        Ui.addRow(form, Ui.fieldLabel("Bin ID (e.g. B101):"), 16, false);
        Ui.addRow(form, idField, 4, false);
        Ui.addRow(form, Ui.fieldLabel("Location:"), 12, false);
        Ui.addRow(form, locationField, 4, false);
        Ui.addRow(form, Ui.fieldLabel("Floor:"), 12, false);
        Ui.addRow(form, floorBox, 4, false);
        Ui.addRow(form, Ui.fieldLabel("X (metres on floor plan):"), 12, false);
        Ui.addRow(form, xField, 4, false);
        Ui.addRow(form, Ui.fieldLabel("Y (metres on floor plan):"), 12, false);
        Ui.addRow(form, yField, 4, false);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 0));
        buttons.setOpaque(false);
        buttons.add(addButton);
        buttons.add(backButton);
        Ui.addRow(form, buttons, 24, true);
        Ui.addRow(form, formStatus, 12, false);

        JPanel view = new JPanel(new FlowLayout(FlowLayout.CENTER)); // keeps the form at the top
        view.setOpaque(false);
        view.add(form);
        return view;
    }

    /** called when the menu item is clicked and by back */
    public void open() {
        views.show(this, LIST_VIEW);
        load("");
    }

    /** called on logout so the next user doesnt see old data */
    public void clear() {
        model.setBins(List.of());
        listStatus.setText("");
        formStatus.setText("");
        clearForm();
        views.show(this, LIST_VIEW);
    }

    /** loads bins, then shows doneMessage (e.g. "bin deleted") instead of "loading..." */
    private void load(String doneMessage) {
        setBusy(true);
        Ui.showInfo(listStatus, "Loading...");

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
                    if (!doneMessage.isEmpty()) {
                        Ui.showSuccess(listStatus, doneMessage);
                    } else {
                        Ui.showInfo(listStatus, bins.isEmpty() ? "No bins yet." : "");
                    }
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    Ui.showError(listStatus, "Loading was interrupted.");
                } catch (ExecutionException ex) {
                    Ui.showError(listStatus, errorText(ex));
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            Ui.showError(listStatus, "Select a bin in the table first.");
            return;
        }
        // table can be sorted, so turn the view row into the model row
        Bin bin = model.binAt(table.convertRowIndexToModel(row));

        // text starts with "Delete", so swing never reads it as html
        int answer = JOptionPane.showConfirmDialog(this,
                "Delete bin " + bin.id() + " (" + bin.location() + ")? This cannot be undone.",
                "Delete bin", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }

        setBusy(true);
        Ui.showInfo(listStatus, "Deleting...");
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return api.deleteBin(bin.id());
            }

            @Override
            protected void done() {
                try {
                    load(get()); // reload so the table matches the server
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    Ui.showError(listStatus, "Deleting was interrupted.");
                    setBusy(false);
                } catch (ExecutionException ex) {
                    Ui.showError(listStatus, errorText(ex));
                    setBusy(false);
                }
            }
        }.execute();
    }

    private void addBin() {
        String id = idField.getText().trim().toUpperCase(Locale.ROOT); // b101 is fine too
        String location = locationField.getText().trim();
        Optional<String> error = FormValidator.validateNewBin(id, location, xField.getText(), yField.getText());
        if (error.isPresent()) {
            Ui.showError(formStatus, error.get());
            return;
        }
        int x = Integer.parseInt(xField.getText().trim()); // safe, the validator checked it
        int y = Integer.parseInt(yField.getText().trim());
        int floor = Bin.MIN_FLOOR + floorBox.getSelectedIndex(); // items go 1, 2, 3 in order, one is always selected

        setBusy(true);
        Ui.showInfo(formStatus, "Adding...");
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return api.addBin(id, location, floor, x, y);
            }

            @Override
            protected void done() {
                try {
                    // stay on the form, so several bins can be added one after another
                    Ui.showSuccess(formStatus, get());
                    clearForm();
                    idField.requestFocusInWindow();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    Ui.showError(formStatus, "Adding was interrupted.");
                } catch (ExecutionException ex) {
                    Ui.showError(formStatus, errorText(ex)); // fields stay, user can fix them
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    // no double clicks while a request is running
    private void setBusy(boolean busy) {
        openAddButton.setEnabled(!busy);
        deleteButton.setEnabled(!busy);
        refreshButton.setEnabled(!busy);
        addButton.setEnabled(!busy);
        backButton.setEnabled(!busy);
        floorBox.setEnabled(!busy);
    }

    private void clearForm() {
        idField.setText("");
        locationField.setText("");
        floorBox.setSelectedIndex(0);
        xField.setText("");
        yField.setText("");
    }

    // dropdown instead of a text field, so a wrong floor cant be typed at all
    private static JComboBox<Integer> floorChoice() {
        JComboBox<Integer> box = new JComboBox<>();
        for (int floor = Bin.MIN_FLOOR; floor <= Bin.MAX_FLOOR; floor++) {
            box.addItem(floor);
        }
        box.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        box.setPreferredSize(new Dimension(box.getPreferredSize().width, 32)); // same height as text fields
        return box;
    }

    // ApiException = server answered with an error, anything else = no connection
    private static String errorText(ExecutionException ex) {
        if (ex.getCause() instanceof ApiException apiError) {
            return apiError.getMessage();
        }
        return "Cannot reach the server. Is it running?";
    }
}
