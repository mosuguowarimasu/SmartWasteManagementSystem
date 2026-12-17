
package com.wms.client.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.net.URI;

public class RecyclingTipsPanel extends JPanel {

    public RecyclingTipsPanel() {

        setLayout(new BorderLayout(10, 10));
        setBackground(Color.WHITE);
        setBorder(new EmptyBorder(20, 20, 20, 20));

        // Heading
        JLabel heading = new JLabel("Home Recycling Tips");
        heading.setFont(new Font("Arial", Font.BOLD, 24));

        add(heading, BorderLayout.NORTH);

        // Container for recycling tips
        JPanel tipsContainer = new JPanel();

        tipsContainer.setLayout(
                new BoxLayout(tipsContainer, BoxLayout.Y_AXIS)
        );

        tipsContainer.setBackground(Color.WHITE);
        tipsContainer.setMaximumSize(
                new Dimension(450, Integer.MAX_VALUE)
        );

        // Add individual recycling tips
        addTip(tipsContainer, "Hard plastic",
                "Empty and rinse plastic containers before recycling in the red recycling sack.");

        addTip(tipsContainer, "Soft Plastic",
                "Rinse before placing in a general waste bin.");

        addTip(tipsContainer, "Paper and Cardboard",
                "Keep paper and cardboard clean and dry and recycle in the blue recycling sack.");

        addTip(tipsContainer, "Glass",
                "Recycle glass in the blue recycling caddy.");

        addTip(tipsContainer, "Food Waste",
                "Place food waste in the brown food waste caddy.");

        addTip(tipsContainer, "Batteries",
                "Take used batteries to designated battery recycling points.");

        // Collection date tip with clickable link
        addTip(tipsContainer, "Collection date",
                "To find your waste collection date, click here.",
                "https://www.cardiff.gov.uk/article/2115/When-are-my-bins-collected");

        // Centre the tips container
        JPanel centrePanel = new JPanel(new GridBagLayout());
        centrePanel.setBackground(Color.WHITE);

        centrePanel.add(tipsContainer);

        // Allow users to scroll through the tips
        JScrollPane scrollPane = new JScrollPane(centrePanel);

        scrollPane.setBorder(null);

        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        scrollPane.setHorizontalScrollBarPolicy(
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );

        add(scrollPane, BorderLayout.CENTER);
    }

    // Creates an individual recycling tip without a hyperlink
    private void addTip(JPanel container, String title,
                        String description) {

        addTip(container, title, description, null);
    }

    // Creates an individual recycling tip with an optional hyperlink
    private void addTip(JPanel container, String title,
                        String description, String link) {

        JPanel tipPanel = new JPanel();

        tipPanel.setLayout(
                new BoxLayout(tipPanel, BoxLayout.Y_AXIS)
        );

        tipPanel.setBackground(new Color(235, 245, 235));

        tipPanel.setBorder(
                new EmptyBorder(12, 12, 12, 12)
        );

        // Tip heading
        JLabel titleLabel = new JLabel(title);

        titleLabel.setFont(
                new Font("Arial", Font.BOLD, 16)
        );

        JLabel descriptionLabel;

        // Check whether the tip contains a hyperlink
        if (link != null) {

            descriptionLabel = new JLabel(
                    "<html><div style='width:300px'>"
                            + description
                            + " <a href='" + link + "'>View collection dates</a>"
                            + "</div></html>"
            );

            // Change cursor when hovering over the link
            descriptionLabel.setCursor(
                    Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            );

            // Open the link when clicked
            descriptionLabel.addMouseListener(new MouseAdapter() {

                @Override
                public void mouseClicked(MouseEvent e) {

                    try {

                        Desktop.getDesktop().browse(
                                new URI(link)
                        );

                    } catch (Exception ex) {

                        ex.printStackTrace();

                        JOptionPane.showMessageDialog(
                                RecyclingTipsPanel.this,
                                "Unable to open the collection dates website.",
                                "Error",
                                JOptionPane.ERROR_MESSAGE
                        );
                    }
                }
            });

        } else {

            // Normal description without a hyperlink
            descriptionLabel = new JLabel(
                    "<html><div style='width:300px'>"
                            + description
                            + "</div></html>"
            );
        }

        descriptionLabel.setFont(
                new Font("Arial", Font.PLAIN, 13)
        );

        // Add components to the individual tip panel
        tipPanel.add(titleLabel);

        tipPanel.add(
                Box.createVerticalStrut(6)
        );

        tipPanel.add(descriptionLabel);

        tipPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Add tip panel to the main container
        container.add(tipPanel);

        container.add(
                Box.createVerticalStrut(12)
        );
    }
}
