package com.wms.server.http;

import com.sun.net.httpserver.HttpExchange;
import com.wms.server.user.SessionStore;
import com.wms.server.user.Role;
import com.wms.server.user.User;

import java.io.IOException;
import java.util.Optional;

/**
 * checks the token of a request and the role of its user.
 * if the check fails it already sent 401 or 403, the handler just returns
 */
public class AuthCheck {

    public AuthCheck(SessionStore sessions) {
    }

    /** no roles given = any logged in user is fine */
    public Optional<User> check(HttpExchange exchange, Role... allowed) throws IOException {
        throw new UnsupportedOperationException("not implemented");
    }
}
