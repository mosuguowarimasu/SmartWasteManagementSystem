package com.wms.server.http;

import com.wms.common.LoginRequest;
import com.wms.common.LoginResponse;
import com.wms.server.user.SessionStore;
import com.wms.server.user.CsvUserRepository;
import com.wms.server.user.PasswordHasher;
import com.wms.server.user.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.http.HttpResponse;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LoginHandlerTest extends HttpHandlerTestBase {

    @TempDir
    Path tempDir;

    private SessionStore sessions;

    @BeforeEach
    void setUp() throws Exception {
        UserService service = new UserService(
                new CsvUserRepository(tempDir.resolve("users.csv")), new PasswordHasher());
        service.register("alex", "passw1234");
        sessions = new SessionStore();
        startServer("/login", new LoginHandler(service, sessions));
    }

    private String json(String login, String password) {
        return gson.toJson(new LoginRequest(login, password));
    }

    // ---- correct data ----

    @Test
    void validCredentials200WithLoginAndRole() throws Exception {
        HttpResponse<String> response = post(json("alex", "passw1234"));

        assertEquals(200, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        LoginResponse body = gson.fromJson(response.body(), LoginResponse.class);
        assertEquals("alex", body.login());
        assertEquals("USER", body.role());
    }

    @Test
    void validCredentialsGiveTokenOfThisUser() throws Exception {
        HttpResponse<String> response = post(json("alex", "passw1234"));

        String token = gson.fromJson(response.body(), LoginResponse.class).token();
        assertNotNull(token);
        assertEquals("alex", sessions.find(token).orElseThrow().login());
    }

    @Test
    void everyLoginGivesNewToken() throws Exception {
        String first = gson.fromJson(post(json("alex", "passw1234")).body(), LoginResponse.class).token();
        String second = gson.fromJson(post(json("alex", "passw1234")).body(), LoginResponse.class).token();

        assertNotEquals(first, second);
    }

    @Test
    void loginInDifferentCaseReturnsLoginAsRegistered() throws Exception {
        HttpResponse<String> response = post(json("ALEX", "passw1234"));

        assertEquals(200, response.statusCode());
        assertEquals("alex", gson.fromJson(response.body(), LoginResponse.class).login());
    }

    @Test
    void responseNeverContainsPasswordData() throws Exception {
        HttpResponse<String> response = post(json("alex", "passw1234"));

        assertEquals(200, response.statusCode());
        String body = response.body().toLowerCase();
        assertFalse(body.contains("passw1234"));
        assertFalse(body.contains("hash"));
        assertFalse(body.contains("salt"));
    }

    // ---- incorrect data (login-specific) ----

    @Test
    void wrongPassword401() throws Exception {
        assertEquals(401, post(json("alex", "wrongpass1")).statusCode());
    }

    @Test
    void failedLoginGivesNoToken() throws Exception {
        HttpResponse<String> response = post(json("alex", "wrongpass1"));

        assertFalse(response.body().contains("token"));
    }

    @Test
    void unknownLogin401WithSameMessageAsWrongPassword() throws Exception {
        HttpResponse<String> unknownLogin = post(json("nobody", "passw1234"));
        HttpResponse<String> wrongPassword = post(json("alex", "wrongpass1"));

        assertEquals(401, unknownLogin.statusCode());
        assertEquals(401, wrongPassword.statusCode());
        assertEquals(messageOf(wrongPassword), messageOf(unknownLogin));
    }

    @Test
    void missingPassword400() throws Exception {
        assertEquals(400, post("{\"login\":\"alex\"}").statusCode());
    }

    @Test
    void emptyFields400() throws Exception {
        assertEquals(400, post(json("", "")).statusCode());
    }
}
