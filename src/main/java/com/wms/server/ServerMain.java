package com.wms.server;

import com.wms.server.HelloServer;

import java.io.IOException;

public class ServerMain {

    public static void main(String[] args) throws IOException {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HelloServer server = new HelloServer(port);
        server.start();
        System.out.println("WMS server started on port " + server.getPort());
    }
}
