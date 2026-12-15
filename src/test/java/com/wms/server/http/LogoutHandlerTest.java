package com.wms.server.http;

import com.sun.net.httpserver.HttpServer;
import com.wms.server.user.Role;
import com.wms.server.user.SessionStore;
import com.wms.server.user.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;



class LogoutHandlerTest {

    private final HttpClient client = HttpClient.newHttpClient();
    private SessionStore sessions;
    private HttpServer server;

    @BeforeEach
    void setUp() throws Exception {
        sessions = new SessionStore();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/logout", new LogoutHandler(sessions));
        server.start();
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    private HttpRequest.Builder request() {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/logout"));
    }

    private HttpResponse<String> send(HttpRequest request) throws Exception {
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void logoutForgetsToken() throws Exception {
        String token = sessions.create(new User("alex", Role.USER, new byte[16], new byte[32]));

        HttpResponse<String> response = send(request()
                .header("Authorization", "Bearer " + token)
                .POST(HttpRequest.BodyPublishers.noBody()).build());

        assertEquals(200, response.statusCode());
        assertTrue(sessions.find(token).isEmpty());
    }

    @Test
    void logoutWithoutToken200() throws Exception {
        // nothing to forget, but the result is the same: client is logged out
        assertEquals(200, send(request().POST(HttpRequest.BodyPublishers.noBody()).build()).statusCode());
    }

    @Test
    void getRequest405WithAllowHeader() throws Exception {
        HttpResponse<String> response = send(request().GET().build());

        assertEquals(405, response.statusCode());
        assertEquals(Optional.of("POST"), response.headers().firstValue("Allow"));
    }
}
