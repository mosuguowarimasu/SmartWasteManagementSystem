package com.wms.server.http;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.wms.common.MessageResponse;
import com.wms.common.Report;
import com.wms.common.ReportRequest;
import com.wms.server.report.ReportException;
import com.wms.server.report.ReportService;
import com.wms.server.user.User;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/** POST /reports - any logged in user reports a bin */
public class ReportsHandler implements HttpHandler {

    private static final String BASE_PATH = "/reports";
    // 500 characters of description can be up to ~2000 bytes in utf-8, plus the other fields
    private static final int MAX_BODY_BYTES = 4096;

    private final ReportService reports;
    private final AuthCheck guard;
    private final Gson gson = new Gson();

    public ReportsHandler(ReportService reports, AuthCheck guard) {
        this.reports = reports;
        this.guard = guard;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!"POST".equals(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().set("Allow", "POST");
                HttpJson.send(exchange, 405, new MessageResponse("Use POST."));
                return;
            }
            handleSubmit(exchange);
        }
    }

    private void handleSubmit(HttpExchange exchange) throws IOException {
        // context "/reports" also catches "/reports/anything"
        if (!BASE_PATH.equals(exchange.getRequestURI().getPath())) {
            HttpJson.send(exchange, 404, new MessageResponse("Not found."));
            return;
        }
        // no roles = every logged in user can report
        Optional<User> user = guard.check(exchange);
        if (user.isEmpty()) {
            return; // guard already answered 401
        }

        byte[] bodyBytes = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (bodyBytes.length > MAX_BODY_BYTES) {
            HttpJson.send(exchange, 413, new MessageResponse("Request body is too large."));
            return;
        }
        ReportRequest request;
        try {
            request = gson.fromJson(new String(bodyBytes, StandardCharsets.UTF_8), ReportRequest.class);
        } catch (JsonParseException e) {
            HttpJson.send(exchange, 400, new MessageResponse("Request body is not valid JSON."));
            return;
        }

        try {
            Report report = reports.submit(user.get().login(), request);
            // 201 = something new was created on the server
            HttpJson.send(exchange, 201,
                    new MessageResponse("Report " + report.id() + " for bin " + report.binId() + " sent."));
        } catch (ReportException e) {
            int status = e.getReason() == ReportException.Reason.BIN_NOT_FOUND ? 404 : 400;
            HttpJson.send(exchange, status, new MessageResponse(e.getMessage()));
        } catch (RuntimeException e) {
            e.printStackTrace(); // details only in the server log
            HttpJson.send(exchange, 500, new MessageResponse("Internal server error."));
        }
    }
}
