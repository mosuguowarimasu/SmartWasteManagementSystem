package com.wms.client;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.wms.common.AddBinRequest;
import com.wms.common.Bin;
import com.wms.common.ChangeRoleRequest;
import com.wms.common.LoginRequest;
import com.wms.common.LoginResponse;
import com.wms.common.MessageResponse;
import com.wms.common.RegisterRequest;
import com.wms.common.Report;
import com.wms.common.ReportRequest;
import com.wms.common.ReportType;
import com.wms.common.UserInfo;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;


public class ApiClient {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
    private final Gson gson = new Gson();
    private final URI baseUri;
    // set by login, cleared by logout. volatile: written in a background thread, read in others
    private volatile String token;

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
                token = body.token(); // ui never sees it, every next request takes it from here
                return LoginResult.success(body.login(), body.role());
            }
            return LoginResult.failure("Unexpected response from server.");
        }
        return LoginResult.failure(extractMessage(response));
    }

    /** all bins, only works for collector and staff */
    public List<Bin> getBins() throws IOException, InterruptedException, ApiException {
        return readBins(getJson("/bins"));
    }

    /** up to 3 bins that can be used now, closest to the chosen point first. any role */
    public List<Bin> getNearestBins(String pointId) throws IOException, InterruptedException, ApiException {
        // "?point=S1" is the query: extra info for a GET, a GET has no body
        String encoded = URLEncoder.encode(pointId, StandardCharsets.UTF_8);
        return readBins(getJson("/bins/nearest?point=" + encoded));
    }

    /** bins to empty in visiting order, collectors only */
    public List<Bin> getRoute() throws IOException, InterruptedException, ApiException {
        return readBins(getJson("/route"));
    }

    /** collector marks a bin as emptied. returns the server's message, throws ApiException if the server said no */
    public String emptyBin(String id) throws IOException, InterruptedException, ApiException {
        // same encoding as in deleteBin. post without a body: the address already says everything
        String encoded = URLEncoder.encode(id, StandardCharsets.UTF_8).replace("+", "%20");
        HttpRequest.Builder request = HttpRequest.newBuilder(baseUri.resolve("/bins/" + encoded + "/empty"))
                .POST(HttpRequest.BodyPublishers.noBody());
        return messageOrThrow(sendWithToken(request));
    }

    /** 200 = json array of bins, anything else = ApiException with the server's message */
    private List<Bin> readBins(HttpResponse<String> response) throws ApiException {
        if (response.statusCode() != 200) {
            throw new ApiException(response.statusCode(), extractMessage(response));
        }
        try {
            // json array -> java array -> list. Bin checks its own fields while being built
            Bin[] bins = gson.fromJson(response.body(), Bin[].class);
            return bins == null ? List.of() : List.of(bins);
        } catch (RuntimeException e) { // gson wraps errors from the Bin constructor in a plain RuntimeException
            throw new ApiException(response.statusCode(), "Unexpected response from server.");
        }
    }

    /** staff only. returns the server's message, throws ApiException if the server said no */
    public String addBin(String id, String location, int floor, int x, int y)
            throws IOException, InterruptedException, ApiException {
        HttpRequest.Builder request = HttpRequest.newBuilder(baseUri.resolve("/bins"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(new AddBinRequest(id, location, floor, x, y))));
        return messageOrThrow(sendWithToken(request));
    }

    /** staff only. returns the server's message, throws ApiException if the server said no */
    public String deleteBin(String id) throws IOException, InterruptedException, ApiException {
        // id becomes part of the address, so encode it: "N 05" -> "N%2005". urlencoder makes
        // space a "+", which in a path is a real plus, so swap it for %20
        String encoded = URLEncoder.encode(id, StandardCharsets.UTF_8).replace("+", "%20");
        HttpRequest.Builder request = HttpRequest.newBuilder(baseUri.resolve("/bins/" + encoded)).DELETE();
        return messageOrThrow(sendWithToken(request));
    }

    /** every login with its role, staff only */
    public List<UserInfo> getUsers() throws IOException, InterruptedException, ApiException {
        HttpResponse<String> response = getJson("/users");
        if (response.statusCode() != 200) {
            throw new ApiException(response.statusCode(), extractMessage(response));
        }
        try {
            UserInfo[] users = gson.fromJson(response.body(), UserInfo[].class);
            return users == null ? List.of() : List.of(users);
        } catch (RuntimeException e) { // not json, or null inside the array
            throw new ApiException(response.statusCode(), "Unexpected response from server.");
        }
    }

    /** staff gives the user a new role. returns the server's message, throws ApiException if the server said no */
    public String changeRole(String login, String role) throws IOException, InterruptedException, ApiException {
        // login goes into the address, so encode it like the bin id
        String encoded = URLEncoder.encode(login, StandardCharsets.UTF_8).replace("+", "%20");
        HttpRequest.Builder request = HttpRequest.newBuilder(baseUri.resolve("/users/" + encoded + "/role"))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(gson.toJson(new ChangeRoleRequest(role))));
        return messageOrThrow(sendWithToken(request));
    }

    /** any role reports a problem with a bin. returns the server's message, throws ApiException if the server said no */
    public String reportBin(String binId, ReportType type, String description)
            throws IOException, InterruptedException, ApiException {
        HttpRequest.Builder request = HttpRequest.newBuilder(baseUri.resolve("/reports"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(new ReportRequest(binId, type, description))));
        return messageOrThrow(sendWithToken(request));
    }

    /** open reports for report alerts, staff only */
    public List<Report> getOpenReports() throws IOException, InterruptedException, ApiException {
        HttpResponse<String> response = getJson("/reports");
        if (response.statusCode() != 200) {
            throw new ApiException(response.statusCode(), extractMessage(response));
        }
        try {
            Report[] reports = gson.fromJson(response.body(), Report[].class);
            return reports == null ? List.of() : List.of(reports);
        } catch (RuntimeException e) { // not json, or null inside the array
            throw new ApiException(response.statusCode(), "Unexpected response from server.");
        }
    }

    /** staff marks a report fixed. returns the server's message, throws ApiException if the server said no */
    public String resolveReport(String id) throws IOException, InterruptedException, ApiException {
        // same as emptyBin: post without a body, the address says everything
        String encoded = URLEncoder.encode(id, StandardCharsets.UTF_8).replace("+", "%20");
        HttpRequest.Builder request = HttpRequest.newBuilder(baseUri.resolve("/reports/" + encoded + "/resolve"))
                .POST(HttpRequest.BodyPublishers.noBody());
        return messageOrThrow(sendWithToken(request));
    }

    /** tells the server to forget the token, then forgets it here too */
    public void logout() throws IOException, InterruptedException {
        String current = token;
        if (current == null) {
            return; // not logged in, nothing to tell the server
        }
        token = null; // forget it even if the request below fails
        HttpRequest request = HttpRequest.newBuilder(baseUri.resolve("/logout"))
                .timeout(REQUEST_TIMEOUT)
                .header("Authorization", "Bearer " + current)
                .POST(HttpRequest.BodyPublishers.noBody())
                .build();
        http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    /** GET with the session token, for endpoints that need a logged in user */
    private HttpResponse<String> getJson(String path) throws IOException, InterruptedException {
        return sendWithToken(HttpRequest.newBuilder(baseUri.resolve(path)).GET());
    }

    /** any method (GET, POST, DELETE) with the session token in the authorization header */
    private HttpResponse<String> sendWithToken(HttpRequest.Builder request) throws IOException, InterruptedException {
        request.timeout(REQUEST_TIMEOUT);
        String current = token;
        if (current != null) {
            request.header("Authorization", "Bearer " + current);
        }
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    /** 2xx = return the server's message, anything else = ApiException with it */
    private String messageOrThrow(HttpResponse<String> response) throws ApiException {
        String message = extractMessage(response);
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new ApiException(response.statusCode(), message);
        }
        return message;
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
            return (body != null && body.login() != null && body.role() != null && body.token() != null) ? body : null;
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
