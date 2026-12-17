package com.wms.server.http;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.wms.common.ChangeRoleRequest;
import com.wms.common.MessageResponse;
import com.wms.common.UserInfo;
import com.wms.server.user.AuthException;
import com.wms.server.user.Role;
import com.wms.server.user.SessionStore;
import com.wms.server.user.User;
import com.wms.server.user.UserService;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * permissions, staff only:
 * GET /users - every login with its role
 * PUT /users/{login}/role - give the user a new role, body {"role":"COLLECTOR"}
 */
public class UsersHandler implements HttpHandler {

    private static final String BASE_PATH = "/users";
    private static final String ROLE_SUFFIX = "/role";
    private static final int MAX_BODY_BYTES = 1024;

    private final UserService users;
    private final SessionStore sessions;
    private final AuthCheck guard;
    private final Gson gson = new Gson();

    public UsersHandler(UserService users, SessionStore sessions, AuthCheck guard) {
        this.users = users;
        this.sessions = sessions;
        this.guard = guard;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            switch (exchange.getRequestMethod()) {
                case "GET" -> handleList(exchange);
                // put = replace the value that is there, the role already exists and gets a new value
                case "PUT" -> handleChangeRole(exchange);
                default -> {
                    exchange.getResponseHeaders().set("Allow", "GET, PUT");
                    HttpJson.send(exchange, 405, new MessageResponse("Use GET or PUT."));
                }
            }
        }
    }

    private void handleList(HttpExchange exchange) throws IOException {
        // context "/users" also catches "/users/anything"
        if (!BASE_PATH.equals(exchange.getRequestURI().getPath())) {
            HttpJson.send(exchange, 404, new MessageResponse("Not found."));
            return;
        }
        if (guard.check(exchange, Role.STAFF).isEmpty()) {
            return; // guard already answered 401 or 403
        }
        try {
            // only login and role go out, salt and hash stay here
            List<UserInfo> list = users.allUsers().stream()
                    .map(user -> new UserInfo(user.login(), user.role().name()))
                    .sorted(Comparator.comparing(UserInfo::login, String.CASE_INSENSITIVE_ORDER))
                    .toList();
            HttpJson.send(exchange, 200, list);
        } catch (RuntimeException e) {
            e.printStackTrace(); // details only in the server log
            HttpJson.send(exchange, 500, new MessageResponse("Internal server error."));
        }
    }

    private void handleChangeRole(HttpExchange exchange) throws IOException {
        // "/users/winston12/role" -> "winston12". getPath() is already decoded
        String path = exchange.getRequestURI().getPath();
        if (!path.startsWith(BASE_PATH + "/") || !path.endsWith(ROLE_SUFFIX)
                || path.length() <= (BASE_PATH + "/" + ROLE_SUFFIX).length()) {
            HttpJson.send(exchange, 404, new MessageResponse("Not found."));
            return;
        }
        String login = path.substring(BASE_PATH.length() + 1, path.length() - ROLE_SUFFIX.length());

        Optional<User> staff = guard.check(exchange, Role.STAFF);
        if (staff.isEmpty()) {
            return;
        }

        byte[] bodyBytes = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (bodyBytes.length > MAX_BODY_BYTES) {
            HttpJson.send(exchange, 413, new MessageResponse("Request body is too large."));
            return;
        }
        ChangeRoleRequest request;
        try {
            request = gson.fromJson(new String(bodyBytes, StandardCharsets.UTF_8), ChangeRoleRequest.class);
        } catch (JsonParseException e) {
            HttpJson.send(exchange, 400, new MessageResponse("Request body is not valid JSON."));
            return;
        }
        Optional<Role> role = parseRole(request);
        if (role.isEmpty()) {
            HttpJson.send(exchange, 400, new MessageResponse("Role must be one of USER, COLLECTOR, STAFF."));
            return;
        }

        try {
            users.changeRole(staff.get().login(), login, role.get());
            // their token still says the old role, so log them out. next login gets the new one
            sessions.removeAllFor(login);
            HttpJson.send(exchange, 200, new MessageResponse("Role of " + login + " changed to " + role.get() + "."));
        } catch (AuthException e) {
            int status = e.getReason() == AuthException.Reason.OWN_ROLE ? 409 : 404;
            HttpJson.send(exchange, status, new MessageResponse(e.getMessage()));
        } catch (RuntimeException e) {
            e.printStackTrace();
            HttpJson.send(exchange, 500, new MessageResponse("Internal server error."));
        }
    }

    // empty body, missing role or a role that doesnt exist = empty
    private static Optional<Role> parseRole(ChangeRoleRequest request) {
        if (request == null || request.role() == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(Role.valueOf(request.role()));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
