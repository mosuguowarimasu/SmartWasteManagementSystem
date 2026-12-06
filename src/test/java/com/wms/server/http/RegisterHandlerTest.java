package com.wms.server.http;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpServer;
import com.wms.common.MessageResponse;
import com.wms.common.RegisterRequest;
import com.wms.server.user.CsvUserRepository;
import com.wms.server.user.PasswordHasher;
import com.wms.server.user.Role;
import com.wms.server.user.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;


class RegisterHandlerTest {

    @TempDir
    Path tempDir;

    private HttpServer server;
    private CsvUserRepository repository;
    private final HttpClient client = HttpClient.newHttpClient();
    private final Gson gson = new Gson();

    @BeforeEach
    void setUp() throws IOException {
        repository = new CsvUserRepository(tempDir.resolve("users.csv"));
        startServer(new UserService(repository, new PasswordHasher()));
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private void startServer(UserService service) throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/register", new RegisterHandler(service));
        server.start();
    }

    private URI registerUri() {
        return URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/register");
    }

    private HttpResponse<String> post(String json) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(registerUri())
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private String json(String login, String password) {
        return gson.toJson(new RegisterRequest(login, password));
    }

    private String messageOf(HttpResponse<String> response) {
        return gson.fromJson(response.body(), MessageResponse.class).message();
    }

    @Test
    void validRequest201AndSaves() throws Exception {
        HttpResponse<String> response = post(json("alex", "passw1234"));

        assertEquals(201, response.statusCode());
        assertTrue(messageOf(response).contains("registered"));
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertTrue(repository.findByLogin("alex").isPresent());
    }

    @Test
    void clientCannotChooseRole() throws Exception {
        // extra field "role" in the json must be ignored
        HttpResponse<String> response = post("{\"login\":\"alex\",\"password\":\"passw1234\",\"role\":\"STAFF\"}");

        assertEquals(201, response.statusCode());
        assertEquals(Role.USER, repository.findByLogin("alex").orElseThrow().role());
    }

    @Test
    void duplicateLogin409() throws Exception {
        post(json("alex", "passw1234"));

        HttpResponse<String> response = post(json("ALEX", "qwert123"));

        assertEquals(409, response.statusCode());
    }

    @Test
    void invalidLogin400() throws Exception {
        HttpResponse<String> response = post(json("a", "passw1234"));

        assertEquals(400, response.statusCode());
        assertTrue(repository.findByLogin("a").isEmpty());
    }

    @Test
    void shortPassword400() throws Exception {
        HttpResponse<String> response = post(json("alex", "pass"));

        assertEquals(400, response.statusCode());
        assertTrue(repository.findByLogin("alex").isEmpty());
    }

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
        HttpRequest request = HttpRequest.newBuilder(registerUri()).GET().build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(405, response.statusCode());
        assertEquals(Optional.of("POST"), response.headers().firstValue("Allow"));
    }
}
