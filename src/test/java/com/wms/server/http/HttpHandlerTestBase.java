package com.wms.server.http;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import com.wms.common.MessageResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Common part of all tests of POST-only JSON endpoints.
 * A subclass starts the server for its handler in @BeforeEach (startServer) and adds
 * its own tests. The tests below are inherited, so every endpoint is checked the same way.
 */
abstract class HttpHandlerTestBase {

    protected final Gson gson = new Gson();
    private final HttpClient client = HttpClient.newHttpClient();
    private HttpServer server;
    private String path;

    /** Starts a real server on a free port with ONE endpoint: the handler under test. */
    protected void startServer(String path, HttpHandler handler) throws IOException {
        this.path = path;
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext(path, handler);
        server.start();
    }

    @AfterEach
    void stopServer() {
        if (server != null) {
            server.stop(0);
        }
    }

    private URI uri() {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path);
    }

    protected HttpResponse<String> post(String json) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(uri())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    protected HttpResponse<String> get() throws IOException, InterruptedException {
        return client.send(HttpRequest.newBuilder(uri()).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    protected String messageOf(HttpResponse<String> response) {
        return gson.fromJson(response.body(), MessageResponse.class).message();
    }

    // ---- tests every endpoint must pass ----

    @Test
    void brokenJson400() throws Exception {
        assertEquals(400, post("{qwerty").statusCode());
    }

    @Test
    void emptyBody400() throws Exception {
        assertEquals(400, post("").statusCode());
    }

    @Test
    void missingFields400() throws Exception {
        assertEquals(400, post("{}").statusCode());
    }

    @Test
    void tooLargeBody413() throws Exception {
        String hugeBody = "{\"login\":\"" + "a".repeat(10_000) + "\"}";

        assertEquals(413, post(hugeBody).statusCode());
    }

    @Test
    void getRequest405WithAllowHeader() throws Exception {
        HttpResponse<String> response = get();

        assertEquals(405, response.statusCode());
        assertEquals(Optional.of("POST"), response.headers().firstValue("Allow"));
    }
}
