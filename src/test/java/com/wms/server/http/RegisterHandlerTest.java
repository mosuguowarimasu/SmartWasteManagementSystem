package com.wms.server.http;

import com.wms.common.RegisterRequest;
import com.wms.server.user.CsvUserRepository;
import com.wms.server.user.PasswordHasher;
import com.wms.server.user.Role;
import com.wms.server.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.http.HttpResponse;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class RegisterHandlerTest extends HttpHandlerTestBase {

    @TempDir
    Path tempDir;

    private CsvUserRepository repository;

    @BeforeEach
    void setUp() throws IOException {
        repository = new CsvUserRepository(tempDir.resolve("users.csv"));
        startServer("/register", new RegisterHandler(new UserService(repository, new PasswordHasher())));
    }

    private String json(String login, String password) {
        return gson.toJson(new RegisterRequest(login, password));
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

        assertEquals(409, post(json("ALEX", "qwert123")).statusCode());
    }

    @Test
    void invalidLogin400() throws Exception {
        assertEquals(400, post(json("a", "passw1234")).statusCode());
        assertTrue(repository.findByLogin("a").isEmpty());
    }

    @Test
    void shortPassword400() throws Exception {
        assertEquals(400, post(json("alex", "pass")).statusCode());
        assertTrue(repository.findByLogin("alex").isEmpty());
    }
}
