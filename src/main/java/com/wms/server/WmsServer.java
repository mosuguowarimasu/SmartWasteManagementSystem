package com.wms.server;

import com.sun.net.httpserver.HttpServer;
import com.wms.server.http.RegisterHandler;
import com.wms.server.user.UserService;

import java.io.IOException;
import java.net.InetSocketAddress;

public class WmsServer {

    private final HttpServer server;

    public WmsServer(int port, UserService userService) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/register", new RegisterHandler(userService));
    }

    public void start() {
        server.start();
    }

    public void stop() {
        server.stop(0);
    }

    public int getPort() {
        return server.getAddress().getPort();
    }
}
