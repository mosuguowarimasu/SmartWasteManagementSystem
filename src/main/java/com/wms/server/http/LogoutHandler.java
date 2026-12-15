package com.wms.server.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.wms.common.MessageResponse;
import com.wms.server.user.SessionStore;

import java.io.IOException;

/** handles POST /logout: forgets the token so it cant be used again */
public class LogoutHandler implements HttpHandler {

    private final SessionStore sessions;

    public LogoutHandler(SessionStore sessions) {
        this.sessions = sessions;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!"POST".equals(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().set("Allow", "POST");
                HttpJson.send(exchange, 405, new MessageResponse("Use POST."));
                return;
            }
            // no token or unknown token is still 200: either way the client ends up logged out
            sessions.remove(AuthCheck.tokenOf(exchange));
            HttpJson.send(exchange, 200, new MessageResponse("Logged out."));
        }
    }
}
