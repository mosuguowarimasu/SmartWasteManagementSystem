package com.wms.client;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

/** Talks to the SWMS server over HTTP. */
public class ApiClient {

    private final HttpClient http = HttpClient.newHttpClient();
    private final URI baseUri;

    public ApiClient(String baseUrl) {
        this.baseUri = URI.create(baseUrl);
    }

    public String hello() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(baseUri.resolve("/hello")).GET().build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Server returned status " + response.statusCode());
        }
        return response.body();
    }
}
