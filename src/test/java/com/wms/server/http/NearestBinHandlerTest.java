package com.wms.server.http;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpServer;
import com.wms.common.Bin;
import com.wms.common.BinCondition;
import com.wms.server.bin.CsvBinRepository;
import com.wms.server.bin.EuclideanDistance;
import com.wms.server.bin.NearestBinFinder;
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

class NearestBinHandlerTest {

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
        AuthCheck guard = new AuthCheck(sessions);
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        // both contexts like in WmsServer, to check the request lands in the right one
        server.createContext("/bins", new BinsHandler(bins, guard));
        server.createContext("/bins/nearest",
                new NearestBinHandler(bins, guard, new NearestBinFinder(new EuclideanDistance())));
        server.start();

        // part of floor 1 from the seed
        bins.save(new Bin("B101", "Office 1.01", BinCondition.GOOD, 35, 1, 2, 11));
        bins.save(new Bin("B102", "Office 1.02", BinCondition.GOOD, 72, 1, 8, 11));
        bins.save(new Bin("B103", "Cafe", BinCondition.GOOD, 91, 1, 14, 11));
        bins.save(new Bin("B104", "Toilets floor 1", BinCondition.GOOD, 20, 1, 20, 11));
        bins.save(new Bin("B105", "Corridor floor 1", BinCondition.GOOD, 55, 1, 1, 8));
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private HttpRequest.Builder request(Role role, String pathAndQuery) {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + server.getAddress().getPort() + pathAndQuery));
        if (role != null) {
            String token = sessions.create(new User("someone", role, new byte[16], new byte[32]));
            request.header("Authorization", "Bearer " + token);
        }
        return request;
    }

    private HttpResponse<String> get(Role role, String pathAndQuery) throws Exception {
        return client.send(request(role, pathAndQuery).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private List<String> idsOf(HttpResponse<String> response) {
        return List.of(gson.fromJson(response.body(), Bin[].class)).stream().map(Bin::id).toList();
    }

    @Test
    void userGetsThreeClosestFromStairs() throws Exception {
        HttpResponse<String> response = get(Role.USER, "/bins/nearest?point=S1");

        assertEquals(200, response.statusCode());
        assertEquals(List.of("B105", "B101", "B102"), idsOf(response));
    }

    @Test
    void nearestDoesNotGoToBinsHandler() throws Exception {
        // BinsHandler would say 403 to a user, so 200 means the longer context won
        assertEquals(200, get(Role.USER, "/bins/nearest?point=S1").statusCode());
        assertEquals(403, get(Role.USER, "/bins").statusCode());
    }

    @Test
    void unknownPoint400() throws Exception {
        assertEquals(400, get(Role.USER, "/bins/nearest?point=X9").statusCode());
    }

    @Test
    void missingPoint400() throws Exception {
        assertEquals(400, get(Role.USER, "/bins/nearest").statusCode());
    }

    @Test
    void notLoggedIn401() throws Exception {
        assertEquals(401, get(null, "/bins/nearest?point=S1").statusCode());
    }
}
