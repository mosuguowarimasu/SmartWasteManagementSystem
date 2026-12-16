package com.wms.server.http;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpServer;
import com.wms.common.Bin;
import com.wms.common.BinCondition;
import com.wms.server.bin.CsvBinRepository;
import com.wms.server.bin.EuclideanDistance;
import com.wms.server.bin.RoutePlanner;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RouteHandlerTest {

    @TempDir
    Path tempDir;

    private final Gson gson = new Gson();
    private final HttpClient client = HttpClient.newHttpClient();
    private SessionStore sessions;
    private HttpServer server;

    @BeforeEach
    void setUp() throws Exception {
        sessions = new SessionStore();
        CsvBinRepository bins = new CsvBinRepository(tempDir.resolve("bins.csv"));
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/route",
                new RouteHandler(bins, new AuthCheck(sessions), new RoutePlanner(new EuclideanDistance())));
        server.start();

        // part of the seed: two full bins on floor 1, one broken on floor 2, one half empty
        bins.save(new Bin("B103", "Cafe", BinCondition.GOOD, 91, 1, 14, 11));
        bins.save(new Bin("B105", "Corridor floor 1", BinCondition.GOOD, 75, 1, 1, 8));
        bins.save(new Bin("B101", "Office 1.01", BinCondition.GOOD, 35, 1, 2, 11));
        bins.save(new Bin("B204", "Office 2.03", BinCondition.DAMAGED, 10, 2, 10, 1));
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private HttpResponse<String> get(Role role) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/route"));
        if (role != null) {
            String token = sessions.create(new User("someone", role, new byte[16], new byte[32]));
            request.header("Authorization", "Bearer " + token);
        }
        return client.send(request.GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void collectorGetsBinsInRouteOrder() throws Exception {
        HttpResponse<String> response = get(Role.COLLECTOR);

        assertEquals(200, response.statusCode());
        List<String> ids = List.of(gson.fromJson(response.body(), Bin[].class)).stream().map(Bin::id).toList();
        assertEquals(List.of("B105", "B103", "B204"), ids);
    }

    @Test
    void staffAndUser403() throws Exception {
        assertEquals(403, get(Role.STAFF).statusCode());
        assertEquals(403, get(Role.USER).statusCode());
    }

    @Test
    void notLoggedIn401() throws Exception {
        assertEquals(401, get(null).statusCode());
    }
}
