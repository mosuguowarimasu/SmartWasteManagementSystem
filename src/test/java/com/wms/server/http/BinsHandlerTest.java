package com.wms.server.http;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpServer;
import com.wms.common.Bin;
import com.wms.common.BinCondition;
import com.wms.server.user.SessionStore;
import com.wms.server.bin.CsvBinRepository;
import com.wms.server.user.Role;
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
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class BinsHandlerTest {

    @TempDir
    Path tempDir;

    private final Gson gson = new Gson();
    private final HttpClient client = HttpClient.newHttpClient();
    private SessionStore sessions;
    private CsvBinRepository bins;
    private HttpServer server;

    @BeforeEach
    void setUp() throws Exception {
        sessions = new SessionStore();
        bins = new CsvBinRepository(tempDir.resolve("bins.csv"));
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/bins", new BinsHandler(bins, new AuthCheck(sessions)));
        server.start();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private HttpRequest.Builder request(Role role) {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/bins"));
        if (role != null) {
            String token = sessions.create(new User("someone", role, new byte[16], new byte[32]));
            request.header("Authorization", "Bearer " + token);
        }
        return request;
    }

    private HttpResponse<String> get(Role role) throws Exception {
        return client.send(request(role).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    // ---- allowed ----

    @Test
    void collectorGetsAllBinsAsJson() throws Exception {
        Bin nexus = new Bin("N03", "Nexus", BinCondition.GOOD, 34, 10, 20);
        Bin kitchen = new Bin("B15", "Kitchen_2", BinCondition.DAMAGED, 89, 150, 40);
        bins.save(nexus);
        bins.save(kitchen);

        HttpResponse<String> response = get(Role.COLLECTOR);

        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertEquals(List.of(nexus, kitchen), List.of(gson.fromJson(response.body(), Bin[].class)));
    }

    @Test
    void staffGetsBins() throws Exception {
        assertEquals(200, get(Role.STAFF).statusCode());
    }

    @Test
    void noBinsGivesEmptyArray() throws Exception {
        HttpResponse<String> response = get(Role.COLLECTOR);

        assertEquals(200, response.statusCode());
        assertEquals("[]", response.body());
    }

    // ---- not allowed ----

    @Test
    void regularUser403() throws Exception {
        assertEquals(403, get(Role.USER).statusCode());
    }

    @Test
    void notLoggedIn401() throws Exception {
        assertEquals(401, get(null).statusCode());
    }

    @Test
    void postRequest405WithAllowHeader() throws Exception {
        HttpResponse<String> response = client.send(
                request(Role.COLLECTOR).POST(HttpRequest.BodyPublishers.ofString("{}")).build(),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(405, response.statusCode());
        assertEquals(Optional.of("GET"), response.headers().firstValue("Allow"));
    }
}
