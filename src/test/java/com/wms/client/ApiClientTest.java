package com.wms.client;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;

/** client against a fake server that returns fixed answers and remembers what it got */
class ApiClientTest {

    private HttpServer server;
    private ApiClient api;
    private String loginAnswer;
    // authorization headers that reached /logout, "none" if header was missing
    private final List<String> logoutHeaders = new CopyOnWriteArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        loginAnswer = "{\"login\":\"alex\",\"role\":\"COLLECTOR\",\"token\":\"abc123\"}";
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/login", exchange -> answer(exchange, 200, loginAnswer));
        server.createContext("/logout", exchange -> {
            String header = exchange.getRequestHeaders().getFirst("Authorization");
            logoutHeaders.add(header == null ? "none" : header);
            answer(exchange, 200, "{\"message\":\"Logged out.\"}");
        });
        server.start();
        api = new ApiClient("http://127.0.0.1:" + server.getAddress().getPort());
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    static void answer(HttpExchange exchange, int status, String json) throws IOException {
        try (exchange) {
            byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    @Test
    void loginReturnsLoginAndRole() throws Exception {
        LoginResult result = api.login("alex", "passw1234");

        assertTrue(result.isSuccess());
        assertEquals("alex", result.login());
        assertEquals("COLLECTOR", result.role());
    }

    @Test
    void loginAnswerWithoutTokenIsFailure() throws Exception {
        loginAnswer = "{\"login\":\"alex\",\"role\":\"COLLECTOR\"}";

        assertFalse(api.login("alex", "passw1234").isSuccess());
    }

    @Test
    void logoutSendsTokenFromLogin() throws Exception {
        api.login("alex", "passw1234");

        api.logout();

        assertEquals(List.of("Bearer abc123"), logoutHeaders);
    }

    @Test
    void secondLogoutSendsNothing() throws Exception {
        api.login("alex", "passw1234");

        api.logout();
        api.logout();

        assertEquals(1, logoutHeaders.size());
    }

    @Test
    void logoutWithoutLoginSendsNothing() throws Exception {
        api.logout();

        assertTrue(logoutHeaders.isEmpty());
    }
}
