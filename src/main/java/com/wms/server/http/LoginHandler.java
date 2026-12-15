package com.wms.server.http;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.wms.common.LoginRequest;
import com.wms.common.LoginResponse;
import com.wms.common.MessageResponse;
import com.wms.server.user.AuthException;
import com.wms.server.user.SessionStore;
import com.wms.server.user.User;
import com.wms.server.user.UserService;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;


/** Handles POST /login: reads JSON, calls UserService, answers with a status code and JSON. */
public class LoginHandler implements HttpHandler {

    private static final int MAX_BODY_BYTES = 4096;

    private final UserService userService;
    private final SessionStore sessions;
    private final Gson gson = new Gson();

    public LoginHandler(UserService userService, SessionStore sessions) {
        this.userService = userService;
        this.sessions = sessions;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!"POST".equals(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().set("Allow", "POST");
                sendJson(exchange, 405, new MessageResponse("Use POST."));
                return;
            }

            byte[] bodyBytes = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
            if (bodyBytes.length > MAX_BODY_BYTES) {
                sendJson(exchange, 413, new MessageResponse("Request body is too large."));
                return;
            }

            LoginRequest request;
            try {
                request = gson.fromJson(new String(bodyBytes, StandardCharsets.UTF_8), LoginRequest.class);
            } catch (JsonParseException e) {
                sendJson(exchange, 400, new MessageResponse("Request body is not valid JSON."));
                return;
            }
            if (request == null) { // Gson returns null for an empty body
                sendJson(exchange, 400, new MessageResponse("Request body is empty."));
                return;
            }

            try {
                User user = userService.login(request.login(), request.password());
                String token = sessions.create(user); // only after password was checked
                sendJson(exchange, 200, new LoginResponse(user.login(), user.role().name(), token));
            } catch (AuthException e) {
                int status = e.getReason() == AuthException.Reason.INVALID_CREDENTIALS ? 401 : 400;
                sendJson(exchange, status, new MessageResponse(e.getMessage()));
            } catch (RuntimeException e) {
                e.printStackTrace(); // details only in the server log
                sendJson(exchange, 500, new MessageResponse("Internal server error."));
            }
        }
    }

    private void sendJson(HttpExchange exchange, int status, Object body) throws IOException {
        byte[] bytes = gson.toJson(body).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
