package com.wms.client.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.util.Arrays;

/** Shared look of all screens (colors, fonts, factories), so panels contain only layout and logic. */

final class Ui {

    static final Color BACKGROUND = new Color(0xD9D9D9);
    static final Color BANNER = new Color(0x0B2533);
    static final Color BUTTON = new Color(0x4AA3DF);
    static final Color BUTTON_PRESSED = new Color(0x3283BD);
    static final Color BUTTON_DISABLED = new Color(0xB5BDC4);
    static final Color BUTTON_SELECTED = new Color(0xC8C656); // chosen menu item, as in the prototype
    static final Color NEUTRAL = new Color(0x808080);
    static final Color NEUTRAL_PRESSED = new Color(0x666666);
    static final Color ERROR = new Color(0xB00020);
    static final Color SUCCESS = new Color(0x1B7F3B);
    static final Color INFO = new Color(0x333333);

    static final int FORM_WIDTH = 280;
    private static final int ARC = 12;
    private static final String FONT = Font.SANS_SERIF;

    private Ui() {
    }

    static JLabel banner(String text) {
        JLabel label = new JLabel(text, SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getBackground());
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), ARC, ARC);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        label.setOpaque(false); // we paint the rounded background ourselves
        label.setBackground(BANNER);
        label.setForeground(Color.WHITE);
        label.setFont(new Font(FONT, Font.BOLD, 20));
        label.setBorder(new EmptyBorder(12, 20, 12, 20));
        return label;
    }

    static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(FONT, Font.PLAIN, 14));
        return label;
    }

    static JTextField textField() {
        JTextField field = new JTextField();
        styleField(field);
        return field;
    }

    static JPasswordField passwordField() {
        JPasswordField field = new JPasswordField();
        styleField(field);
        return field;
    }

    private static void styleField(JTextField field) {
        field.setFont(new Font(FONT, Font.PLAIN, 14));
        field.setBorder(new CompoundBorder(new LineBorder(Color.BLACK, 1, true), new EmptyBorder(4, 8, 4, 8)));
        field.setPreferredSize(new Dimension(FORM_WIDTH, 32));
    }

    /** Reads the password and immediately clears the field and the temporary char array. */
    static String readAndWipe(JPasswordField field) {
        char[] chars = field.getPassword();
        String text = new String(chars);
        Arrays.fill(chars, '\0');
        field.setText("");
        return text;
    }

    static JButton primaryButton(String text) {
        return filledButton(text, BUTTON, BUTTON_PRESSED);
    }

    /** Grey button for secondary actions (Log out). */
    static JButton neutralButton(String text) {
        return filledButton(text, NEUTRAL, NEUTRAL_PRESSED);
    }

    private static JButton filledButton(String text, Color normal, Color pressed) {
        JButton button = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (!isEnabled()) {
                    g2.setColor(BUTTON_DISABLED);
                } else if (isSelected()) {
                    g2.setColor(BUTTON_SELECTED);
                } else if (getModel().isPressed()) {
                    g2.setColor(pressed);
                } else {
                    g2.setColor(normal);
                }
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), ARC, ARC);
                g2.dispose();
                super.paintComponent(g); // draws the text on top
            }
        };
        button.setContentAreaFilled(false); // we paint the background ourselves
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setForeground(Color.BLACK);
        button.setFont(new Font(FONT, Font.PLAIN, 14));
        button.setBorder(new EmptyBorder(6, 24, 6, 24));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /** Text-only button that looks like a link. */
    static JButton linkButton(String text) {
        JButton button = new JButton(text);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setForeground(new Color(0x1D5FA8));
        button.setFont(new Font(FONT, Font.PLAIN, 13));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    /**
     * Area for messages. A JTextArea, not a JLabel with HTML, because a label would
     * interpret server text as HTML. A JTextArea shows it as plain text and wraps long lines.
     */
    static JTextArea statusArea() {
        JTextArea area = new JTextArea();
        area.setEditable(false);
        area.setFocusable(false);
        area.setOpaque(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setBorder(BorderFactory.createEmptyBorder());
        area.setFont(new Font(FONT, Font.PLAIN, 13));
        area.setPreferredSize(new Dimension(FORM_WIDTH, 44)); // fixed height: layout does not jump
        return area;
    }

    static void showError(JTextArea area, String message) {
        show(area, message, ERROR);
    }

    static void showSuccess(JTextArea area, String message) {
        show(area, message, SUCCESS);
    }

    static void showInfo(JTextArea area, String message) {
        show(area, message, INFO);
    }

    private static void show(JTextArea area, String message, Color color) {
        area.setForeground(color);
        area.setText(message);
    }

    /**
     * Adds a component as the next row of a GridBagLayout column.
     * topGap = empty pixels above the row. centered = center it instead of stretching.
     */
    static void addRow(JPanel form, Component component, int topGap, boolean centered) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = form.getComponentCount(); // next free row
        c.weightx = 1;
        c.insets = new Insets(topGap, 0, 0, 0);
        c.anchor = centered ? GridBagConstraints.CENTER : GridBagConstraints.WEST;
        c.fill = centered ? GridBagConstraints.NONE : GridBagConstraints.HORIZONTAL;
        form.add(component, c);
    }

    /** table of bins, same look on every screen. click a header to sort */
    static JTable binTable(BinTableModel model) {
        JTable table = new JTable(model);
        table.setAutoCreateRowSorter(true);
        table.setRowHeight(22);
        table.getTableHeader().setReorderingAllowed(false);
        DefaultTableCellRenderer centered = new DefaultTableCellRenderer();
        centered.setHorizontalAlignment(SwingConstants.CENTER);
        table.setDefaultRenderer(String.class, centered);
        table.setDefaultRenderer(Integer.class, centered);
        return table;
    }

    /** Transparent column that holds one screen's content. */
    static JPanel formColumn() {
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        return form;
    }
}
