package com.wms.client;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.wms.common.Bin;
import com.wms.common.BinCondition;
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
    private final List<String> binsHeaders = new CopyOnWriteArrayList<>();
    private int binsStatus;
    private String binsAnswer;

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
        binsStatus = 200;
        binsAnswer = "[{\"id\":\"N03\",\"location\":\"Nexus\",\"condition\":\"GOOD\",\"fillPercent\":34,\"x\":10,\"y\":20}]";
        server.createContext("/bins", exchange -> {
            String header = exchange.getRequestHeaders().getFirst("Authorization");
            binsHeaders.add(header == null ? "none" : header);
            answer(exchange, binsStatus, binsAnswer);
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

    // ---- bins ----

    @Test
    void getBinsSendsTokenAndReadsList() throws Exception {
        api.login("alex", "passw1234");

        List<Bin> bins = api.getBins();

        assertEquals(List.of(new Bin("N03", "Nexus", BinCondition.GOOD, 34, 10, 20)), bins);
        assertEquals(List.of("Bearer abc123"), binsHeaders);
    }

    @Test
    void getBinsEmptyList() throws Exception {
        api.login("alex", "passw1234");
        binsAnswer = "[]";

        assertTrue(api.getBins().isEmpty());
    }

    @Test
    void getBinsErrorGivesServerMessage() throws Exception {
        api.login("alex", "passw1234");
        binsStatus = 403;
        binsAnswer = "{\"message\":\"You do not have permission for this action.\"}";

        ApiException e = assertThrows(ApiException.class, () -> api.getBins());
        assertEquals(403, e.getStatus());
        assertEquals("You do not have permission for this action.", e.getMessage());
    }

    @Test
    void getBinsAfterLogoutSendsNoToken() throws Exception {
        api.login("alex", "passw1234");
        api.logout();
        binsStatus = 401;
        binsAnswer = "{\"message\":\"Please log in again.\"}";

        assertThrows(ApiException.class, () -> api.getBins());
        assertEquals(List.of("none"), binsHeaders);
    }

    @Test
    void getBinsBrokenJsonGivesApiException() throws Exception {
        api.login("alex", "passw1234");
        binsAnswer = "not json";

        assertThrows(ApiException.class, () -> api.getBins());
    }

    @Test
    void getBinsInvalidBinGivesApiException() throws Exception {
        api.login("alex", "passw1234");
        binsAnswer = "[{\"id\":\"N03\",\"location\":\"Nexus\",\"condition\":\"GOOD\",\"fillPercent\":150,\"x\":0,\"y\":0}]";

        assertThrows(ApiException.class, () -> api.getBins());
    }
}
