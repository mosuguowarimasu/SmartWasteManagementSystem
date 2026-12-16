package com.wms.server.http;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpServer;
import com.wms.common.ChangeRoleRequest;
import com.wms.common.UserInfo;
import com.wms.server.user.PasswordHasher;
import com.wms.server.user.CsvUserRepository;
import com.wms.server.user.Role;
import com.wms.server.user.SessionStore;
import com.wms.server.user.User;
import com.wms.server.user.UserService;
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

class UsersHandlerTest {

    @TempDir
    Path tempDir;

    private final Gson gson = new Gson();
    private final HttpClient client = HttpClient.newHttpClient();
    private CsvUserRepository repository;
    private SessionStore sessions;
    private HttpServer server;

    @BeforeEach
    void setUp() throws Exception {
        repository = new CsvUserRepository(tempDir.resolve("users.csv"));
        UserService users = new UserService(repository, new PasswordHasher());
        users.createStaffIfMissing("staff", "staff1234");
        users.register("winston12", "passw12344");

        sessions = new SessionStore();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/users", new UsersHandler(users, sessions, new AuthCheck(sessions)));
        server.start();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    // token of a logged in user, null = not logged in
    private String login(String login, Role role) {
        return sessions.create(new User(login, role, new byte[16], new byte[32]));
    }

    private HttpRequest.Builder request(String token, String path) {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + server.getAddress().getPort() + path));
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        return request;
    }

    private HttpResponse<String> get(String token) throws Exception {
        return client.send(request(token, "/users").GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> changeRole(String token, String login, String json) throws Exception {
        HttpRequest put = request(token, "/users/" + login + "/role")
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return client.send(put, HttpResponse.BodyHandlers.ofString());
    }

    private String roleJson(String role) {
        return gson.toJson(new ChangeRoleRequest(role));
    }

    // ---- GET /users ----

    @Test
    void staffGetsLoginsAndRolesWithoutPasswords() throws Exception {
        HttpResponse<String> response = get(login("staff", Role.STAFF));

        assertEquals(200, response.statusCode());
        assertEquals(List.of(new UserInfo("staff", "STAFF"), new UserInfo("winston12", "USER")),
                List.of(gson.fromJson(response.body(), UserInfo[].class)));
        assertFalse(response.body().contains("salt"));
        assertFalse(response.body().contains("hash"));
    }

    @Test
    void collector403AndNotLoggedIn401() throws Exception {
        assertEquals(403, get(login("winston12", Role.COLLECTOR)).statusCode());
        assertEquals(401, get(null).statusCode());
    }

    // ---- PUT /users/{login}/role ----

    @Test
    void staffChangesRoleAndUserIsLoggedOut() throws Exception {
        String winstonToken = login("winston12", Role.USER);

        HttpResponse<String> response = changeRole(login("staff", Role.STAFF), "winston12", roleJson("COLLECTOR"));

        assertEquals(200, response.statusCode());
        assertEquals(Role.COLLECTOR, repository.findByLogin("winston12").orElseThrow().role());
        // old token still had role USER, so it must stop working
        assertTrue(sessions.find(winstonToken).isEmpty());
    }

    @Test
    void ownRole409() throws Exception {
        assertEquals(409, changeRole(login("staff", Role.STAFF), "staff", roleJson("USER")).statusCode());
        assertEquals(Role.STAFF, repository.findByLogin("staff").orElseThrow().role());
    }

    @Test
    void unknownUser404() throws Exception {
        assertEquals(404, changeRole(login("staff", Role.STAFF), "nobody", roleJson("USER")).statusCode());
    }

    @Test
    void unknownRoleOrBrokenJson400() throws Exception {
        String staff = login("staff", Role.STAFF);

        assertEquals(400, changeRole(staff, "winston12", roleJson("ADMIN")).statusCode());
        assertEquals(400, changeRole(staff, "winston12", "{}").statusCode());
        assertEquals(400, changeRole(staff, "winston12", "{qwerty").statusCode());
        assertEquals(Role.USER, repository.findByLogin("winston12").orElseThrow().role());
    }

    @Test
    void nonStaffCannotChangeRoles403() throws Exception {
        assertEquals(403, changeRole(login("winston12", Role.USER), "winston12", roleJson("STAFF")).statusCode());
        assertEquals(Role.USER, repository.findByLogin("winston12").orElseThrow().role());
    }
}
