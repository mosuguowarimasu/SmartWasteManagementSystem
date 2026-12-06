package com.wms.client;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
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
        String json = gson.toJson(new RegisterRequest(login, password));
        HttpRequest request = HttpRequest.newBuilder(baseUri.resolve("/register"))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        return new ApiResult(response.statusCode(), extractMessage(response));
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
