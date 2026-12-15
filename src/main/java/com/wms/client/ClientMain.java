package com.wms.client;

import com.wms.client.ui.MainFrame;

import javax.swing.*;

public class ClientMain {

    public static void main(String[] args) {
        String serverUrl = args.length > 0
                ? args[0]
                : System.getenv().getOrDefault("SERVER_URL", "http://localhost:8080");
        ApiClient api = new ApiClient(serverUrl);

        SwingUtilities.invokeLater(() -> new MainFrame(api).setVisible(true));
    }
}
