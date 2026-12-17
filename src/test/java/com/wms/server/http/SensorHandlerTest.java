package com.wms.server.http;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpServer;
import com.wms.common.Bin;
import com.wms.common.BinCondition;
import com.wms.common.SensorConfig;
import com.wms.common.SensorReading;
import com.wms.server.bin.CsvBinRepository;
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

class SensorHandlerTest {

    private static final String KEY = "test-key";

    @TempDir
    Path tempDir;

    private final Gson gson = new Gson();
    private final HttpClient client = HttpClient.newHttpClient();
    private CsvBinRepository bins;
    private HttpServer server;

    @BeforeEach
    void setUp() throws Exception {
        bins = new CsvBinRepository(tempDir.resolve("bins.csv"));
        bins.add(new Bin("B103", "Room 103", BinCondition.DAMAGED, 30, 1, 5, 2));
        bins.add(new Bin("B201", "Room 201", BinCondition.GOOD, 40, 2, 3, 4));
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/sensor", new SensorHandler(bins, KEY));
        server.start();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private HttpRequest.Builder request(String key) {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/sensor/readings"));
        if (key != null) {
            request.header(SensorConfig.KEY_HEADER, key);
        }
        return request;
    }

    private HttpResponse<String> send(String key, String json) throws Exception {
        HttpRequest post = request(key).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)).build();
        return client.send(post, HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> readAll(String key) throws Exception {
        return client.send(request(key).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private Bin bin(String id) {
        return bins.findById(id).orElseThrow();
    }

    @Test
    void readingUpdatesOnlyFill() throws Exception {
        assertEquals(200, send(KEY, "{\"binId\":\"B103\",\"fillPercent\":72}").statusCode());

        assertEquals(72, bin("B103").fillPercent());
        assertEquals(BinCondition.DAMAGED, bin("B103").condition()); // sensor measures fill only
    }

    @Test
    void getReturnsFillOfEveryBin() throws Exception {
        HttpResponse<String> response = readAll(KEY);

        assertEquals(200, response.statusCode());
        assertEquals(List.of(new SensorReading("B103", 30), new SensorReading("B201", 40)),
                List.of(gson.fromJson(response.body(), SensorReading[].class)));
    }

    @Test
    void wrongOrMissingKey401() throws Exception {
        assertEquals(401, send("wrong", "{\"binId\":\"B103\",\"fillPercent\":99}").statusCode());
        assertEquals(401, send(null, "{\"binId\":\"B103\",\"fillPercent\":99}").statusCode());
        assertEquals(401, readAll("wrong").statusCode());
        assertEquals(30, bin("B103").fillPercent());
    }

    @Test
    void unknownBin404() throws Exception {
        assertEquals(404, send(KEY, "{\"binId\":\"X999\",\"fillPercent\":50}").statusCode());
    }

    @Test
    void badReading400() throws Exception {
        assertEquals(400, send(KEY, "{\"binId\":\"B103\",\"fillPercent\":101}").statusCode());
        assertEquals(400, send(KEY, "{\"binId\":\"B103\",\"fillPercent\":-1}").statusCode());
        assertEquals(400, send(KEY, "{\"binId\":\"B103\"}").statusCode());
        assertEquals(400, send(KEY, "{qwerty").statusCode());
        assertEquals(30, bin("B103").fillPercent());
    }

    @Test
    void tooLargeBody413() throws Exception {
        assertEquals(413, send(KEY, "{\"binId\":\"" + "a".repeat(10_000) + "\"}").statusCode());
    }
}
