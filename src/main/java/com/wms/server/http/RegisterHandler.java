package com.wms.server.http;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.wms.common.MessageResponse;
import com.wms.common.RegisterRequest;
import com.wms.server.user.RegistrationException;
import com.wms.server.user.User;
import com.wms.server.user.UserService;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/** Handles POST /register: reads JSON, calls UserService, answers with a status code and JSON. */
public class RegisterHandler implements HttpHandler {

    // A login + password request is tiny. Anything bigger is refused without parsing.
    private static final int MAX_BODY_BYTES = 4096;

    private final UserService userService;
    private final Gson gson = new Gson();

    public RegisterHandler(UserService userService) {
        this.userService = userService;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) { // closes the exchange when we are done, whatever happens
            if (!"POST".equals(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().set("Allow", "POST");
                sendJson(exchange, 405, "Use POST.");
                return;
            }

            // Read at most MAX+1 bytes: one extra byte is enough to know the body is too big.
            byte[] bodyBytes = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
            if (bodyBytes.length > MAX_BODY_BYTES) {
                sendJson(exchange, 413, "Request body is too large.");
                return;
            }

            RegisterRequest request;
            try {
                request = gson.fromJson(new String(bodyBytes, StandardCharsets.UTF_8), RegisterRequest.class);
            } catch (JsonParseException e) {
                sendJson(exchange, 400, "Request body is not valid JSON.");
                return;
            }
            if (request == null) { // Gson returns null for an empty body
                sendJson(exchange, 400, "Request body is empty.");
                return;
            }

            try {
                User user = userService.register(request.login(), request.password());
                sendJson(exchange, 201, "User '" + user.login() + "' registered.");
            } catch (RegistrationException e) {
                int status = switch (e.getReason()) {
                    case LOGIN_TAKEN -> 409;
                    case INVALID_LOGIN, INVALID_PASSWORD -> 400;
                };
                sendJson(exchange, status, e.getMessage());
            } catch (RuntimeException e) {
                // Our own bug or a storage problem. Details go to the server log only,
                // the client gets a generic message.
                e.printStackTrace();
                sendJson(exchange, 500, "Internal server error.");
            }
        }
    }

    private void sendJson(HttpExchange exchange, int status, String message) throws IOException {
        byte[] body = gson.toJson(new MessageResponse(message)).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(body);
        }
    }
}
