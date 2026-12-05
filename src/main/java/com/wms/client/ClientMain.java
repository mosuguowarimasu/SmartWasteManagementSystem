package com.wms.client;

import com.wms.client.ApiClient;

import javax.swing.*;
import java.awt.*;

public class ClientMain {

    public static void main(String[] args) {
        String serverUrl = "http://localhost:8080";

        if (args.length > 0) {
            serverUrl = args[0];
        } else if (System.getenv("SERVER_URL") != null) {
            serverUrl = System.getenv("SERVER_URL");
        }

        ApiClient api = new ApiClient(serverUrl);

        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("WMS Client");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            JButton button = new JButton("Say hello to server");
            JLabel label = new JLabel("Press the button", SwingConstants.CENTER);

            button.addActionListener(e -> {
                button.setEnabled(false);
                new SwingWorker<String, Void>() {
                    @Override
                    protected String doInBackground() throws Exception {
                        return api.hello();
                    }

                    @Override
                    protected void done() {
                        try {
                            label.setText(get());
                        } catch (Exception ex) {
                            label.setText("Error: " + ex.getMessage());
                        }
                        button.setEnabled(true);
                    }
                }.execute();
            });

            frame.setLayout(new BorderLayout(10, 10));
            frame.add(label, BorderLayout.CENTER);
            frame.add(button, BorderLayout.SOUTH);
            frame.setSize(350, 150);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}
