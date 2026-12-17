package com.wms.client;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.wms.common.AddBinRequest;
import com.wms.common.Bin;
import com.wms.common.BinCondition;
import com.wms.common.Report;
import com.wms.common.ReportType;
import com.wms.common.UserInfo;
import com.google.gson.Gson;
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
    // "METHOD /path" and body of every request to /bins
    private final List<String> binsRequests = new CopyOnWriteArrayList<>();
    private final List<String> binsBodies = new CopyOnWriteArrayList<>();
    // "path?query" and authorization header of every request to /bins/nearest
    private final List<String> nearestRequests = new CopyOnWriteArrayList<>();
    private final List<String> nearestHeaders = new CopyOnWriteArrayList<>();
    private int nearestStatus;
    private String nearestAnswer;
    private final List<String> routeHeaders = new CopyOnWriteArrayList<>();
    // "METHOD /path", body and authorization header of every request to /users
    private final List<String> usersRequests = new CopyOnWriteArrayList<>();
    private final List<String> usersBodies = new CopyOnWriteArrayList<>();
    private final List<String> usersHeaders = new CopyOnWriteArrayList<>();
    private int usersStatus;
    private String usersAnswer;
    private final List<String> reportsBodies = new CopyOnWriteArrayList<>();
    private final List<String> reportsHeaders = new CopyOnWriteArrayList<>();
    private final List<String> reportsRequests = new CopyOnWriteArrayList<>();
    private String reportsAnswer;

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
        binsAnswer = "[{\"id\":\"N03\",\"location\":\"Nexus\",\"condition\":\"GOOD\",\"fillPercent\":34,\"floor\":1,\"x\":10,\"y\":20}]";
        server.createContext("/bins", exchange -> {
            String header = exchange.getRequestHeaders().getFirst("Authorization");
            binsHeaders.add(header == null ? "none" : header);
            binsRequests.add(exchange.getRequestMethod() + " " + exchange.getRequestURI().getRawPath());
            binsBodies.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            answer(exchange, binsStatus, binsAnswer);
        });
        nearestStatus = 200;
        nearestAnswer = "[{\"id\":\"B105\",\"location\":\"Corridor floor 1\",\"condition\":\"GOOD\",\"fillPercent\":55,\"floor\":1,\"x\":1,\"y\":8}]";
        server.createContext("/bins/nearest", exchange -> {
            String header = exchange.getRequestHeaders().getFirst("Authorization");
            nearestHeaders.add(header == null ? "none" : header);
            nearestRequests.add(exchange.getRequestMethod() + " " + exchange.getRequestURI().getRawPath()
                    + "?" + exchange.getRequestURI().getRawQuery());
            answer(exchange, nearestStatus, nearestAnswer);
        });
        server.createContext("/route", exchange -> {
            String header = exchange.getRequestHeaders().getFirst("Authorization");
            routeHeaders.add(header == null ? "none" : header);
            answer(exchange, 200, binsAnswer);
        });
        usersStatus = 200;
        usersAnswer = "[{\"login\":\"staff\",\"role\":\"STAFF\"},{\"login\":\"winston12\",\"role\":\"USER\"}]";
        server.createContext("/users", exchange -> {
            String header = exchange.getRequestHeaders().getFirst("Authorization");
            usersHeaders.add(header == null ? "none" : header);
            usersRequests.add(exchange.getRequestMethod() + " " + exchange.getRequestURI().getRawPath());
            usersBodies.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            answer(exchange, usersStatus, usersAnswer);
        });
        reportsAnswer = "{\"message\":\"Report R1 for bin B103 sent.\"}";
        server.createContext("/reports", exchange -> {
            String header = exchange.getRequestHeaders().getFirst("Authorization");
            reportsHeaders.add(header == null ? "none" : header);
            reportsBodies.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            reportsRequests.add(exchange.getRequestMethod() + " " + exchange.getRequestURI().getRawPath());
            answer(exchange, 200, reportsAnswer);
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
    void logoutSendsTokenFromLogin() throws Exception {
        api.login("alex", "passw1234");

        api.logout();

        assertEquals(List.of("Bearer abc123"), logoutHeaders);
    }

    // ---- bins ----

    @Test
    void getBinsSendsTokenAndReadsList() throws Exception {
        api.login("alex", "passw1234");

        List<Bin> bins = api.getBins();

        assertEquals(List.of(new Bin("N03", "Nexus", BinCondition.GOOD, 34, 1, 10, 20)), bins);
        assertEquals(List.of("Bearer abc123"), binsHeaders);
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
    void getBinsInvalidBinGivesApiException() throws Exception {
        api.login("alex", "passw1234");
        binsAnswer = "[{\"id\":\"N03\",\"location\":\"Nexus\",\"condition\":\"GOOD\",\"fillPercent\":150,\"floor\":1,\"x\":0,\"y\":0}]";

        assertThrows(ApiException.class, () -> api.getBins());
    }

    // ---- adding a bin ----

    @Test
    void addBinSendsPostWithTokenAndJson() throws Exception {
        api.login("alex", "passw1234");
        binsStatus = 201;
        binsAnswer = "{\"message\":\"Bin N05 added.\"}";

        api.addBin("N05", "Nexus", 1, 10, 20);

        assertEquals(List.of("POST /bins"), binsRequests);
        assertEquals(List.of("Bearer abc123"), binsHeaders);
        assertEquals(new AddBinRequest("N05", "Nexus", 1, 10, 20),
                new Gson().fromJson(binsBodies.getFirst(), AddBinRequest.class));
    }

    @Test
    void addBinTakenIdGivesApiException() throws Exception {
        api.login("alex", "passw1234");
        binsStatus = 409;
        binsAnswer = "{\"message\":\"Bin N05 already exists.\"}";

        ApiException e = assertThrows(ApiException.class, () -> api.addBin("N05", "Nexus", 1, 10, 20));
        assertEquals(409, e.getStatus());
        assertEquals("Bin N05 already exists.", e.getMessage());
    }

    // ---- deleting a bin ----

    @Test
    void deleteBinSendsDeleteToBinAddressWithToken() throws Exception {
        api.login("alex", "passw1234");
        binsAnswer = "{\"message\":\"Bin N05 deleted.\"}";

        assertEquals("Bin N05 deleted.", api.deleteBin("N05"));

        assertEquals(List.of("DELETE /bins/N05"), binsRequests);
        assertEquals(List.of("Bearer abc123"), binsHeaders);
    }

    @Test
    void deleteUnknownBinGivesApiException() throws Exception {
        api.login("alex", "passw1234");
        binsStatus = 404;
        binsAnswer = "{\"message\":\"Bin X99 not found.\"}";

        ApiException e = assertThrows(ApiException.class, () -> api.deleteBin("X99"));
        assertEquals(404, e.getStatus());
    }

    // ---- nearest bins ----

    @Test
    void nearestBinsSendsPointAndToken() throws Exception {
        api.login("alex", "passw1234");

        List<Bin> bins = api.getNearestBins("S1");

        assertEquals(List.of(new Bin("B105", "Corridor floor 1", BinCondition.GOOD, 55, 1, 1, 8)), bins);
        assertEquals(List.of("GET /bins/nearest?point=S1"), nearestRequests);
        assertEquals(List.of("Bearer abc123"), nearestHeaders);
        assertTrue(binsRequests.isEmpty()); // went to /bins/nearest, not to /bins
    }

    @Test
    void nearestBinsErrorGivesServerMessage() throws Exception {
        api.login("alex", "passw1234");
        nearestStatus = 400;
        nearestAnswer = "{\"message\":\"Unknown location point.\"}";

        ApiException e = assertThrows(ApiException.class, () -> api.getNearestBins("X9"));
        assertEquals(400, e.getStatus());
        assertEquals("Unknown location point.", e.getMessage());
    }

    // ---- route ----

    @Test
    void routeSendsTokenAndReadsList() throws Exception {
        api.login("alex", "passw1234");

        List<Bin> bins = api.getRoute();

        assertEquals(List.of(new Bin("N03", "Nexus", BinCondition.GOOD, 34, 1, 10, 20)), bins);
        assertEquals(List.of("Bearer abc123"), routeHeaders);
    }

    @Test
    void emptyBinSendsPostToEmptyAddressWithToken() throws Exception {
        api.login("alex", "passw1234");
        binsAnswer = "{\"message\":\"Bin B103 emptied.\"}";

        assertEquals("Bin B103 emptied.", api.emptyBin("B103"));
        assertEquals(List.of("POST /bins/B103/empty"), binsRequests);
        assertEquals(List.of("Bearer abc123"), binsHeaders);
    }

    @Test
    void getUsersSendsTokenAndReadsList() throws Exception {
        api.login("alex", "passw1234");

        assertEquals(List.of(new UserInfo("staff", "STAFF"), new UserInfo("winston12", "USER")), api.getUsers());
        assertEquals(List.of("GET /users"), usersRequests);
        assertEquals(List.of("Bearer abc123"), usersHeaders);
    }

    @Test
    void changeRoleSendsPutWithRoleAndToken() throws Exception {
        api.login("alex", "passw1234");
        usersAnswer = "{\"message\":\"Role of winston12 changed to COLLECTOR.\"}";

        assertEquals("Role of winston12 changed to COLLECTOR.", api.changeRole("winston12", "COLLECTOR"));
        assertEquals(List.of("PUT /users/winston12/role"), usersRequests);
        assertEquals(List.of("{\"role\":\"COLLECTOR\"}"), usersBodies);
        assertEquals(List.of("Bearer abc123"), usersHeaders);
    }

    @Test
    void changeOwnRoleGivesApiExceptionWithServerMessage() throws Exception {
        usersStatus = 409;
        usersAnswer = "{\"message\":\"You cannot change your own role.\"}";

        ApiException ex = assertThrows(ApiException.class, () -> api.changeRole("staff", "USER"));

        assertEquals(409, ex.getStatus());
        assertEquals("You cannot change your own role.", ex.getMessage());
    }

    @Test
    void reportBinSendsTypeAndDescriptionWithToken() throws Exception {
        api.login("alex", "passw1234");

        assertEquals("Report R1 for bin B103 sent.", api.reportBin("B103", ReportType.OVERFLOW, "full, again"));
        assertEquals(List.of("{\"binId\":\"B103\",\"type\":\"OVERFLOW\",\"description\":\"full, again\"}"),
                reportsBodies);
        assertEquals(List.of("Bearer abc123"), reportsHeaders);
    }

    @Test
    void getOpenReportsSendsTokenAndReadsList() throws Exception {
        api.login("alex", "passw1234");
        reportsAnswer = "[{\"id\":\"R1\",\"binId\":\"B103\",\"type\":\"DAMAGED\",\"description\":\"lid broken\","
                + "\"reporter\":\"winston12\",\"created\":\"2026-12-17T10:15\",\"resolved\":false}]";

        assertEquals(List.of(new Report("R1", "B103", ReportType.DAMAGED, "lid broken", "winston12",
                "2026-12-17T10:15", false)), api.getOpenReports());
        assertEquals(List.of("GET /reports"), reportsRequests);
        assertEquals(List.of("Bearer abc123"), reportsHeaders);
    }

    @Test
    void resolveReportSendsPostToResolveAddress() throws Exception {
        api.login("alex", "passw1234");
        reportsAnswer = "{\"message\":\"Report R1 fixed, bin B103 is back in order.\"}";

        assertEquals("Report R1 fixed, bin B103 is back in order.", api.resolveReport("R1"));
        assertEquals(List.of("POST /reports/R1/resolve"), reportsRequests);
    }
}
