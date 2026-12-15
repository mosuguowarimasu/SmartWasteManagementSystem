package com.wms.server.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.wms.server.user.SessionStore;

import java.io.IOException;

/** handles POST /logout: forgets the token so it cant be used again */
public class LogoutHandler implements HttpHandler {

    public LogoutHandler(SessionStore sessions) {
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        throw new UnsupportedOperationException("not implemented");
    }
}
