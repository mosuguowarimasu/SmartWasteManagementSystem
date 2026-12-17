
package com.wms.client.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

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

        // Add individual recycling tips
        addTip(tipsContainer, "Hard plastic",
                "Empty and rinse plastic containers before recycling in the red recycling sack.");

        addTip(tipsContainer, "Soft Plastic",
                "rinse before placing in a general waste bin");

        addTip(tipsContainer, "Paper and Cardboard",
                "Keep paper and cardboard clean and dry and recycle in the blue recycling sack.");

        addTip(tipsContainer, "Glass",
                "Recycle glass in the blue recycling caddy.");

        addTip(tipsContainer, "Food Waste",
                "Place food waste in the brown food waste caddy.");

        addTip(tipsContainer, "Batteries",
                "Take used batteries to designated battery recycling points.");

        addTip(tipsContainer, "Collection date",
                "To find your waste collection date, go to https://www.cardiff.gov.uk/article/2115/When-are-my-bins-collected .");

        // Allow users to scroll through the tips
        JScrollPane scrollPane = new JScrollPane(tipsContainer);
        scrollPane.setBorder(null);

        add(scrollPane, BorderLayout.CENTER);
    }

    // Creates an individual recycling tip
    private void addTip(JPanel container, String title,
                        String description) {

        JPanel tipPanel = new JPanel();
        tipPanel.setLayout(new BoxLayout(tipPanel, BoxLayout.Y_AXIS));

        tipPanel.setBackground(new Color(235, 245, 235));

        tipPanel.setBorder(
                new EmptyBorder(12, 12, 12, 12)
        );

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(new Font("Arial", Font.BOLD, 16));

        JLabel descriptionLabel = new JLabel(
                "<html><div style='width:350px'>"
                        + description +
                        "</div></html>"
        );

        descriptionLabel.setFont(
                new Font("Arial", Font.PLAIN, 13)
        );

        tipPanel.add(titleLabel);
        tipPanel.add(Box.createVerticalStrut(6));
        tipPanel.add(descriptionLabel);

        tipPanel.setAlignmentX(Component.LEFT_ALIGNMENT);

        container.add(tipPanel);
        container.add(Box.createVerticalStrut(12));
    }
}
