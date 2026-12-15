package com.wms.server.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.wms.server.user.UserService;

import java.io.IOException;

public class LoginHandler implements HttpHandler {

    public LoginHandler(UserService userService) {
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        exchange.sendResponseHeaders(501, -1);
        exchange.close();
    }
}
