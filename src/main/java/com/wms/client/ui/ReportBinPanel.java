package com.wms.client.ui;

import com.wms.client.ApiClient;
import com.wms.client.ApiException;
import com.wms.client.FormValidator;
import com.wms.common.ReportType;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.LineBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

/** "report bin" screen, every role: bin id, what is wrong, optional description */
public class ReportBinPanel extends JPanel {

    // same limit as the server, see ReportService
    private static final int MAX_DESCRIPTION = 500;
    // labels in the dropdown, same order as ReportType.values()
    private static final String[] TYPE_LABELS = {"Overflowing", "Damaged", "Missing"};

    private final ApiClient api;
    private final JTextField binIdField = Ui.textField();
    private final JComboBox<String> typeBox = new JComboBox<>(TYPE_LABELS);
    private final JTextArea descriptionArea = new JTextArea(6, 20);
    private final JLabel counterLabel = Ui.fieldLabel("");
    private final JTextArea status = Ui.statusArea();
    private final JButton sendButton = Ui.primaryButton("Report");

    public ReportBinPanel(ApiClient api) {
        this.api = api;
        setOpaque(false);
        setLayout(new FlowLayout(FlowLayout.CENTER)); // keeps the form at the top

        JLabel title = new JLabel("Report bin:", SwingConstants.CENTER);
        title.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));

        typeBox.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        typeBox.setPreferredSize(new Dimension(Ui.FORM_WIDTH, 32));

        descriptionArea.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        // filter stops typing or pasting past the limit, so the user never hits the server error
        ((AbstractDocument) descriptionArea.getDocument()).setDocumentFilter(new LimitFilter(MAX_DESCRIPTION));
        descriptionArea.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                updateCounter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                updateCounter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                updateCounter();
            }
        });
        JScrollPane descriptionScroll = new JScrollPane(descriptionArea);
        descriptionScroll.setBorder(new LineBorder(Color.BLACK, 1, true));
        updateCounter();

        JPanel form = Ui.formColumn();
        Ui.addRow(form, title, 0, true);
        Ui.addRow(form, Ui.fieldLabel("Bin ID (e.g. B101):"), 16, false);
        Ui.addRow(form, binIdField, 4, false);
        Ui.addRow(form, Ui.fieldLabel("Problem:"), 12, false);
        Ui.addRow(form, typeBox, 4, false);
        Ui.addRow(form, Ui.fieldLabel("Description (optional):"), 12, false);
        Ui.addRow(form, descriptionScroll, 4, false);
        Ui.addRow(form, counterLabel, 2, false);
        Ui.addRow(form, sendButton, 24, true);
        Ui.addRow(form, status, 12, false);
        add(form);

        sendButton.addActionListener(e -> send());
    }

    /** called when the menu item is clicked */
    public void open() {
        status.setText("");
        binIdField.requestFocusInWindow();
    }

    /** called on logout so the next user doesnt see old text */
    public void clear() {
        clearForm();
        status.setText("");
    }

    private void send() {
        String binId = binIdField.getText().trim().toUpperCase(Locale.ROOT); // b101 is fine too
        String description = descriptionArea.getText().trim();
        Optional<String> error = FormValidator.validateReport(binId, description, MAX_DESCRIPTION);
        if (error.isPresent()) {
            Ui.showError(status, error.get());
            return;
        }
        ReportType type = ReportType.values()[typeBox.getSelectedIndex()];

        setBusy(true);
        Ui.showInfo(status, "Sending...");
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return api.reportBin(binId, type, description);
            }

            @Override
            protected void done() {
                try {
                    // stay on this screen, so several bins can be reported one after another
                    Ui.showSuccess(status, get());
                    clearForm();
                    binIdField.requestFocusInWindow();
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    Ui.showError(status, "Sending was interrupted.");
                } catch (ExecutionException ex) {
                    Ui.showError(status, errorText(ex)); // fields stay, user can fix the id
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    private void updateCounter() {
        counterLabel.setText(descriptionArea.getDocument().getLength() + " / " + MAX_DESCRIPTION);
    }

    private void setBusy(boolean busy) {
        sendButton.setEnabled(!busy);
        typeBox.setEnabled(!busy);
    }

    private void clearForm() {
        binIdField.setText("");
        typeBox.setSelectedIndex(0);
        descriptionArea.setText("");
    }

    // ApiException = server answered with an error, anything else = no connection
    private static String errorText(ExecutionException ex) {
        if (ex.getCause() instanceof ApiException apiError) {
            return apiError.getMessage();
        }
        return "Cannot reach the server. Is it running?";
    }

    /** cuts typed or pasted text so the whole text stays within max characters */
    private static class LimitFilter extends DocumentFilter {

        private final int max;

        LimitFilter(int max) {
            this.max = max;
        }

        @Override
        public void insertString(FilterBypass fb, int offset, String text, AttributeSet attrs)
                throws BadLocationException {
            replace(fb, offset, 0, text, attrs);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                throws BadLocationException {
            if (text == null) {
                super.replace(fb, offset, length, null, attrs);
                return;
            }
            int room = max - (fb.getDocument().getLength() - length);
            super.replace(fb, offset, length, text.substring(0, Math.max(0, Math.min(room, text.length()))), attrs);
        }
    }
}
