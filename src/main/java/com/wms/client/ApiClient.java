package com.wms.client;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.wms.common.LoginRequest;
import com.wms.common.LoginResponse;
import com.wms.common.MessageResponse;
import com.wms.common.RegisterRequest;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;


public class ApiClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
    private final Gson gson = new Gson();
    private final URI baseUri;

    public ApiClient(String baseUrl) {
        this.baseUri = URI.create(baseUrl);
    }

    public ApiResult register(String login, String password) throws IOException, InterruptedException {
        HttpResponse<String> response = postJson("/register", new RegisterRequest(login, password));
        return new ApiResult(response.statusCode(), extractMessage(response));
    }

    public LoginResult login(String login, String password) throws IOException, InterruptedException {
        HttpResponse<String> response = postJson("/login", new LoginRequest(login, password));
        if (response.statusCode() == 200) {
            LoginResponse body = parseLoginResponse(response.body());
            if (body != null) {
                return LoginResult.success(body.login(), body.role());
            }
            return LoginResult.failure("Unexpected response from server.");
        }
        return LoginResult.failure(extractMessage(response));
    }

    /** tells the server to forget the token, then forgets it here too */
    public void logout() throws IOException, InterruptedException {
        throw new UnsupportedOperationException("not implemented");
    }

    /** Turns the object into JSON and sends it as the body of a POST request. */
    private HttpResponse<String> postJson(String path, Object body) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(baseUri.resolve(path))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private LoginResponse parseLoginResponse(String json) {
        try {
            LoginResponse body = gson.fromJson(json, LoginResponse.class);
            return (body != null && body.login() != null && body.role() != null) ? body : null;
        } catch (JsonParseException e) {
            return null;
        }
    }

    private String extractMessage(HttpResponse<String> response) {
        try {
            MessageResponse body = gson.fromJson(response.body(), MessageResponse.class);
            if (body != null && body.message() != null) {
                return body.message();
            }
        } catch (JsonParseException ignored) {
        }
        return "Unexpected response from server (status " + response.statusCode() + ").";
    }
}
