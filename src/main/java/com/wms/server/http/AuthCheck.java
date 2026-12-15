package com.wms.server.http;

import com.sun.net.httpserver.HttpExchange;
import com.wms.common.MessageResponse;
import com.wms.server.user.SessionStore;
import com.wms.server.user.Role;
import com.wms.server.user.User;

import java.io.IOException;
import java.util.Arrays;
import java.util.Optional;

/**
 * checks the token of a request and the role of its user.
 * if the check fails it already sent 401 or 403, the handler just returns
 */
public class AuthCheck {

    private static final String BEARER = "Bearer ";

    private final SessionStore sessions;

    public AuthCheck(SessionStore sessions) {
        this.sessions = sessions;
    }

    /** no roles given = any logged in user is fine */
    public Optional<User> check(HttpExchange exchange, Role... allowed) throws IOException {
        Optional<User> user = sessions.find(tokenOf(exchange));

        // 401 = server doesnt know who you are
        if (user.isEmpty()) {
            exchange.getResponseHeaders().set("WWW-Authenticate", "Bearer");
            HttpJson.send(exchange, 401, new MessageResponse("Please log in again."));
            return Optional.empty();
        }

        // 403 = server knows you, but your role cant do this
        if (allowed.length > 0 && !Arrays.asList(allowed).contains(user.get().role())) {
            HttpJson.send(exchange, 403, new MessageResponse("You do not have permission for this action."));
            return Optional.empty();
        }
        return user;
    }

    /** reads "Authorization: Bearer <token>", null if header is missing or has another format */
    static String tokenOf(HttpExchange exchange) {
        String header = exchange.getRequestHeaders().getFirst("Authorization");
        if (header == null || !header.startsWith(BEARER)) {
            return null;
        }
        return header.substring(BEARER.length()).trim();
    }
}
