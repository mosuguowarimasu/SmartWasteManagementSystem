package com.wms.server.http;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpServer;
import com.wms.common.MessageResponse;
import com.wms.server.user.SessionStore;
import com.wms.server.user.Role;
import com.wms.server.user.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AuthCheckTest {

    private final Gson gson = new Gson();
    private final HttpClient client = HttpClient.newHttpClient();
    private SessionStore sessions;
    private HttpServer server;

    @BeforeEach
    void setUp() throws Exception {
        sessions = new SessionStore();
        AuthCheck guard = new AuthCheck(sessions);
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        // fake endpoint only for collectors and staff, answers with the login
        server.createContext("/staff-only", exchange -> {
            try (exchange) {
                Optional<User> user = guard.check(exchange, Role.COLLECTOR, Role.STAFF);
                if (user.isPresent()) {
                    HttpJson.send(exchange, 200, new MessageResponse(user.get().login()));
                }
            }
        });
        // fake endpoint for any logged in user
        server.createContext("/any-user", exchange -> {
            try (exchange) {
                Optional<User> user = guard.check(exchange);
                if (user.isPresent()) {
                    HttpJson.send(exchange, 200, new MessageResponse(user.get().login()));
                }
            }
        });
        server.start();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private HttpResponse<String> get(String path, String authHeader) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path)).GET();
        if (authHeader != null) {
            request.header("Authorization", authHeader);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private String tokenFor(String login, Role role) {
        return sessions.create(new User(login, role, new byte[16], new byte[32]));
    }

    // ---- 401: who are you ----

    @Test
    void noToken401() throws Exception {
        assertEquals(401, get("/staff-only", null).statusCode());
    }

    @Test
    void unknownToken401() throws Exception {
        assertEquals(401, get("/staff-only", "Bearer made-up-token").statusCode());
    }

    @Test
    void tokenWithoutBearerWord401() throws Exception {
        String token = tokenFor("jim", Role.STAFF);

        assertEquals(401, get("/staff-only", token).statusCode());
    }

    @Test
    void removedToken401() throws Exception {
        String token = tokenFor("jim", Role.STAFF);
        sessions.remove(token);

        assertEquals(401, get("/staff-only", "Bearer " + token).statusCode());
    }

    @Test
    void response401IsJsonWithMessageAndBearerHeader() throws Exception {
        HttpResponse<String> response = get("/staff-only", null);

        assertNotNull(gson.fromJson(response.body(), MessageResponse.class).message());
        assertEquals(Optional.of("Bearer"), response.headers().firstValue("WWW-Authenticate"));
    }

    // ---- 403: you are known but not allowed ----

    @Test
    void regularUserOnStaffEndpoint403() throws Exception {
        String token = tokenFor("student", Role.USER);

        HttpResponse<String> response = get("/staff-only", "Bearer " + token);

        assertEquals(403, response.statusCode());
        assertNotNull(gson.fromJson(response.body(), MessageResponse.class).message());
    }

    // ---- allowed ----

    @Test
    void collectorOnStaffEndpoint200() throws Exception {
        String token = tokenFor("driver", Role.COLLECTOR);

        HttpResponse<String> response = get("/staff-only", "Bearer " + token);

        assertEquals(200, response.statusCode());
        assertEquals("driver", gson.fromJson(response.body(), MessageResponse.class).message());
    }

    @Test
    void staffOnStaffEndpoint200() throws Exception {
        String token = tokenFor("jim", Role.STAFF);

        assertEquals(200, get("/staff-only", "Bearer " + token).statusCode());
    }

    @Test
    void anyRoleOnOpenEndpoint200() throws Exception {
        String token = tokenFor("student", Role.USER);

        assertEquals(200, get("/any-user", "Bearer " + token).statusCode());
    }

    @Test
    void openEndpointStillNeedsToken401() throws Exception {
        assertEquals(401, get("/any-user", null).statusCode());
    }
}
