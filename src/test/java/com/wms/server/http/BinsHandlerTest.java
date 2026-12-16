package com.wms.server.http;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpServer;
import com.wms.common.AddBinRequest;
import com.wms.common.Bin;
import com.wms.common.BinCondition;
import com.wms.common.MessageResponse;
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

    private HttpRequest.Builder request(Role role, String path) {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path));
        if (role != null) {
            String token = sessions.create(new User("someone", role, new byte[16], new byte[32]));
            request.header("Authorization", "Bearer " + token);
        }
        return request;
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(Role role) throws Exception {
        return send(request(role, "/bins").GET());
    }

    private HttpResponse<String> post(Role role, String json) throws Exception {
        return send(request(role, "/bins")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)));
    }

    private HttpResponse<String> add(Role role, String id, String location, Integer floor, Integer x, Integer y)
            throws Exception {
        return post(role, gson.toJson(new AddBinRequest(id, location, floor, x, y)));
    }

    private HttpResponse<String> delete(Role role, String path) throws Exception {
        return send(request(role, path).DELETE());
    }

    private String messageOf(HttpResponse<String> response) {
        return gson.fromJson(response.body(), MessageResponse.class).message();
    }

    // ---- GET: allowed ----

    @Test
    void collectorGetsAllBinsAsJson() throws Exception {
        Bin nexus = new Bin("N03", "Nexus", BinCondition.GOOD, 34, 1, 10, 20);
        Bin kitchen = new Bin("B15", "Kitchen_2", BinCondition.DAMAGED, 89, 1, 150, 40);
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

    // ---- GET: not allowed ----

    @Test
    void regularUser403() throws Exception {
        assertEquals(403, get(Role.USER).statusCode());
    }

    @Test
    void notLoggedIn401() throws Exception {
        assertEquals(401, get(null).statusCode());
    }

    @Test
    void getWithIdInPath404() throws Exception {
        assertEquals(404, send(request(Role.STAFF, "/bins/N03").GET()).statusCode());
    }

    @Test
    void putRequest405WithAllowHeader() throws Exception {
        HttpResponse<String> response = send(request(Role.STAFF, "/bins")
                .PUT(HttpRequest.BodyPublishers.ofString("{}")));

        assertEquals(405, response.statusCode());
        assertEquals(Optional.of("GET, POST, DELETE"), response.headers().firstValue("Allow"));
    }

    // ---- POST: adding ----

    @Test
    void staffAddsBin201() throws Exception {
        HttpResponse<String> response = add(Role.STAFF, "N05", "Nexus", 1, 10, 20);

        assertEquals(201, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertNotNull(messageOf(response));
    }

    @Test
    void newBinIsEmptyAndInGoodCondition() throws Exception {
        add(Role.STAFF, "N05", "Nexus", 1, 10, 20);

        assertEquals(List.of(new Bin("N05", "Nexus", BinCondition.GOOD, 0, 1, 10, 20)), bins.findAll());
    }

    @Test
    void spacesAroundIdAndLocationAreTrimmed() throws Exception {
        add(Role.STAFF, " N05 ", "  Nexus ", 1, 10, 20);

        assertEquals(List.of(new Bin("N05", "Nexus", BinCondition.GOOD, 0, 1, 10, 20)), bins.findAll());
    }

    @Test
    void takenId409() throws Exception {
        bins.save(new Bin("N05", "Nexus", BinCondition.GOOD, 40, 1, 10, 20));

        HttpResponse<String> response = add(Role.STAFF, "n05", "Kitchen", 1, 1, 1);

        assertEquals(409, response.statusCode());
        assertEquals(40, bins.findById("N05").orElseThrow().fillPercent()); // old bin untouched
    }

    @Test
    void missingCoordinates400() throws Exception {
        assertEquals(400, add(Role.STAFF, "N05", "Nexus", 1, null, 20).statusCode());
        assertEquals(400, add(Role.STAFF, "N05", "Nexus", 1, 10, null).statusCode());
        assertTrue(bins.findAll().isEmpty());
    }

    @Test
    void floorFromRequestIsSaved() throws Exception {
        add(Role.STAFF, "B204", "Office 2.03", 2, 10, 1);

        assertEquals(2, bins.findById("B204").orElseThrow().floor());
    }

    @Test
    void missingFloor400() throws Exception {
        HttpResponse<String> response = add(Role.STAFF, "N05", "Nexus", null, 10, 20);

        assertEquals(400, response.statusCode());
        assertTrue(bins.findAll().isEmpty());
    }

    @Test
    void floorOutOfRange400() throws Exception {
        assertEquals(400, add(Role.STAFF, "N05", "Nexus", 0, 10, 20).statusCode());
        assertEquals(400, add(Role.STAFF, "N05", "Nexus", 4, 10, 20).statusCode());
        assertTrue(bins.findAll().isEmpty());
    }

    @Test
    void negativeCoordinate400() throws Exception {
        assertEquals(400, add(Role.STAFF, "N05", "Nexus", 1, -1, 20).statusCode());
    }

    @Test
    void coordinateNotANumber400() throws Exception {
        String json = "{\"id\":\"N05\",\"location\":\"Nexus\",\"floor\":1,\"x\":\"ten\",\"y\":20}";

        assertEquals(400, post(Role.STAFF, json).statusCode());
    }

    @Test
    void emptyLocation400() throws Exception {
        assertEquals(400, add(Role.STAFF, "N05", "   ", 1, 10, 20).statusCode());
        assertTrue(bins.findAll().isEmpty());
    }

    @Test
    void commaInLocation400() throws Exception {
        HttpResponse<String> response = add(Role.STAFF, "N05", "Nexus, floor 2", 1, 10, 20);

        assertEquals(400, response.statusCode());
        assertNotNull(messageOf(response));
    }

    @Test
    void tooLongLocation400() throws Exception {
        assertEquals(400, add(Role.STAFF, "N05", "a".repeat(51), 1, 10, 20).statusCode());
    }

    @Test
    void invalidId400() throws Exception {
        assertEquals(400, add(Role.STAFF, "N 05", "Nexus", 1, 10, 20).statusCode());
        assertEquals(400, add(Role.STAFF, "", "Nexus", 1, 10, 20).statusCode());
        assertEquals(400, add(Role.STAFF, null, "Nexus", 1, 10, 20).statusCode());
        assertEquals(400, add(Role.STAFF, "N05/1", "Nexus", 1, 10, 20).statusCode());
        assertTrue(bins.findAll().isEmpty());
    }

    @Test
    void brokenJson400() throws Exception {
        assertEquals(400, post(Role.STAFF, "{qwerty").statusCode());
    }

    @Test
    void emptyBody400() throws Exception {
        assertEquals(400, post(Role.STAFF, "").statusCode());
    }

    @Test
    void tooLargeBody413() throws Exception {
        String hugeBody = "{\"location\":\"" + "a".repeat(10_000) + "\"}";

        assertEquals(413, post(Role.STAFF, hugeBody).statusCode());
    }

    @Test
    void collectorCannotAdd403() throws Exception {
        assertEquals(403, add(Role.COLLECTOR, "N05", "Nexus", 1, 10, 20).statusCode());
        assertTrue(bins.findAll().isEmpty());
    }

    @Test
    void userCannotAdd403() throws Exception {
        assertEquals(403, add(Role.USER, "N05", "Nexus", 1, 10, 20).statusCode());
    }

    @Test
    void notLoggedInCannotAdd401() throws Exception {
        assertEquals(401, add(null, "N05", "Nexus", 1, 10, 20).statusCode());
    }
    // ---- DELETE ----

    @Test
    void staffDeletesBin200() throws Exception {
        bins.save(new Bin("N05", "Nexus", BinCondition.GOOD, 0, 1, 10, 20));
        bins.save(new Bin("B15", "Kitchen_2", BinCondition.GOOD, 0, 1, 150, 40));

        HttpResponse<String> response = delete(Role.STAFF, "/bins/N05");

        assertEquals(200, response.statusCode());
        assertNotNull(messageOf(response));
        assertEquals(List.of("B15"), bins.findAll().stream().map(Bin::id).toList());
    }

    @Test
    void deleteUnknownBin404() throws Exception {
        assertEquals(404, delete(Role.STAFF, "/bins/X99").statusCode());
    }

    @Test
    void deleteWithoutId400() throws Exception {
        assertEquals(400, delete(Role.STAFF, "/bins").statusCode());
        assertEquals(400, delete(Role.STAFF, "/bins/").statusCode());
    }

    @Test
    void collectorCannotDelete403() throws Exception {
        bins.save(new Bin("N05", "Nexus", BinCondition.GOOD, 0, 1, 10, 20));

        assertEquals(403, delete(Role.COLLECTOR, "/bins/N05").statusCode());
        assertTrue(bins.findById("N05").isPresent());
    }

    @Test
    void notLoggedInCannotDelete401() throws Exception {
        bins.save(new Bin("N05", "Nexus", BinCondition.GOOD, 0, 1, 10, 20));

        assertEquals(401, delete(null, "/bins/N05").statusCode());
        assertTrue(bins.findById("N05").isPresent());
    }

}
