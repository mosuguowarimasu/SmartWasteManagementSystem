package com.wms.server.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.wms.common.MessageResponse;
import com.wms.server.user.SessionStore;
import com.wms.server.user.UserService;

import java.io.IOException;

/**
 * permissions, staff only:
 * GET /users - every login with its role
 * PUT /users/{login}/role - give the user a new role, body {"role":"COLLECTOR"}
 */
public class UsersHandler implements HttpHandler {

    private final UserService users;
    private final SessionStore sessions;
    private final AuthCheck guard;

    public UsersHandler(UserService users, SessionStore sessions, AuthCheck guard) {
        this.users = users;
        this.sessions = sessions;
        this.guard = guard;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            HttpJson.send(exchange, 501, new MessageResponse("Not implemented yet.")); // todo
        }
    }
}
