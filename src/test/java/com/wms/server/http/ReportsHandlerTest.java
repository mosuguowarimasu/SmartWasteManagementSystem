package com.wms.server.http;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpServer;
import com.wms.common.Bin;
import com.wms.common.BinCondition;
import com.wms.common.Report;
import com.wms.server.bin.CsvBinRepository;
import com.wms.server.report.JsonReportRepository;
import com.wms.server.report.ReportService;
import com.wms.server.user.Role;
import com.wms.server.user.SessionStore;
import com.wms.server.user.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ReportsHandlerTest {

    @TempDir
    Path tempDir;

    private final Gson gson = new Gson();
    private final HttpClient client = HttpClient.newHttpClient();
    private SessionStore sessions;
    private CsvBinRepository bins;
    private JsonReportRepository reports;
    private HttpServer server;

    @BeforeEach
    void setUp() throws Exception {
        bins = new CsvBinRepository(tempDir.resolve("bins.csv"));
        bins.add(new Bin("B103", "Room 103", BinCondition.GOOD, 30, 1, 5, 2));
        reports = new JsonReportRepository(tempDir.resolve("reports.json"));
        sessions = new SessionStore();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/reports", new ReportsHandler(new ReportService(reports, bins), new AuthCheck(sessions)));
        server.start();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private String login(Role role) {
        return sessions.create(new User("winston12", role, new byte[16], new byte[32]));
    }

    private HttpResponse<String> post(String token, String json) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/reports"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void userReportsBin201() throws Exception {
        HttpResponse<String> response = post(login(Role.USER),
                "{\"binId\":\"B103\",\"type\":\"OVERFLOW\",\"description\":\"full again\"}");

        assertEquals(201, response.statusCode());
        assertEquals(100, bins.findById("B103").orElseThrow().fillPercent());
        assertEquals("winston12", reports.findAll().get(0).reporter()); // taken from the token, not the body
    }

    @Test
    void notLoggedIn401() throws Exception {
        assertEquals(401, post(null, "{\"binId\":\"B103\",\"type\":\"OVERFLOW\"}").statusCode());
    }

    @Test
    void unknownBin404() throws Exception {
        assertEquals(404, post(login(Role.USER), "{\"binId\":\"X999\",\"type\":\"OVERFLOW\"}").statusCode());
    }

    @Test
    void badTypeOrBrokenJson400() throws Exception {
        String token = login(Role.USER);

        assertEquals(400, post(token, "{\"binId\":\"B103\",\"type\":\"BROKEN\"}").statusCode());
        assertEquals(400, post(token, "{}").statusCode());
        assertEquals(400, post(token, "{qwerty").statusCode());
        assertTrue(reports.findAll().isEmpty());
    }

    @Test
    void tooLargeBody413() throws Exception {
        String huge = "{\"binId\":\"B103\",\"type\":\"OVERFLOW\",\"description\":\"" + "a".repeat(10_000) + "\"}";

        assertEquals(413, post(login(Role.USER), huge).statusCode());
    }

    // ---- report alerts, staff only ----

    private HttpResponse<String> getReports(String token) throws Exception {
        HttpRequest get = HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/reports"))
                .header("Authorization", "Bearer " + token).GET().build();
        return client.send(get, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> resolve(String token, String id) throws Exception {
        HttpRequest post = HttpRequest.newBuilder(
                        URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/reports/" + id + "/resolve"))
                .header("Authorization", "Bearer " + token).POST(HttpRequest.BodyPublishers.noBody()).build();
        return client.send(post, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void staffSeesOpenReportsAndResolvesThem() throws Exception {
        post(login(Role.USER), "{\"binId\":\"B103\",\"type\":\"OVERFLOW\"}");
        String staff = login(Role.STAFF);

        HttpResponse<String> list = getReports(staff);
        assertEquals(200, list.statusCode());
        Report[] open = gson.fromJson(list.body(), Report[].class);
        assertEquals(1, open.length);

        assertEquals(200, resolve(staff, open[0].id()).statusCode());
        assertEquals(0, bins.findById("B103").orElseThrow().fillPercent());
        assertEquals(0, gson.fromJson(getReports(staff).body(), Report[].class).length);
        assertEquals(409, resolve(staff, open[0].id()).statusCode()); // second click
        assertEquals(404, resolve(staff, "R99").statusCode());
    }

    @Test
    void onlyStaffSeesAndResolvesReports403() throws Exception {
        post(login(Role.USER), "{\"binId\":\"B103\",\"type\":\"OVERFLOW\"}");

        assertEquals(403, getReports(login(Role.USER)).statusCode());
        assertEquals(403, getReports(login(Role.COLLECTOR)).statusCode());
        assertEquals(403, resolve(login(Role.COLLECTOR), "R1").statusCode());
        assertEquals(100, bins.findById("B103").orElseThrow().fillPercent());
    }
}
