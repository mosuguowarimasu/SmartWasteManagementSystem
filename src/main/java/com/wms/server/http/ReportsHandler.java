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
import com.wms.server.user.Role;
import com.wms.server.user.User;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * POST /reports - any logged in user reports a bin
 * GET /reports - open reports, staff only (report alerts)
 * POST /reports/{id}/resolve - staff marks a report fixed, the bin is put right
 */
public class ReportsHandler implements HttpHandler {

    private static final String BASE_PATH = "/reports";
    private static final String RESOLVE_SUFFIX = "/resolve";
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
            switch (exchange.getRequestMethod()) {
                case "GET" -> handleList(exchange);
                // POST /reports sends a report, POST /reports/{id}/resolve closes one
                case "POST" -> {
                    if (BASE_PATH.equals(exchange.getRequestURI().getPath())) {
                        handleSubmit(exchange);
                    } else {
                        handleResolve(exchange);
                    }
                }
                default -> {
                    exchange.getResponseHeaders().set("Allow", "GET, POST");
                    HttpJson.send(exchange, 405, new MessageResponse("Use GET or POST."));
                }
            }
        }
    }

    private void handleList(HttpExchange exchange) throws IOException {
        if (!BASE_PATH.equals(exchange.getRequestURI().getPath())) {
            HttpJson.send(exchange, 404, new MessageResponse("Not found."));
            return;
        }
        if (guard.check(exchange, Role.STAFF).isEmpty()) {
            return; // guard already answered 401 or 403
        }
        try {
            HttpJson.send(exchange, 200, reports.openReports());
        } catch (RuntimeException e) {
            e.printStackTrace();
            HttpJson.send(exchange, 500, new MessageResponse("Internal server error."));
        }
    }

    private void handleResolve(HttpExchange exchange) throws IOException {
        // "/reports/R3/resolve" -> "R3"
        String path = exchange.getRequestURI().getPath();
        if (!path.startsWith(BASE_PATH + "/") || !path.endsWith(RESOLVE_SUFFIX)
                || path.length() <= (BASE_PATH + "/" + RESOLVE_SUFFIX).length()) {
            HttpJson.send(exchange, 404, new MessageResponse("Not found."));
            return;
        }
        String id = path.substring(BASE_PATH.length() + 1, path.length() - RESOLVE_SUFFIX.length());

        if (guard.check(exchange, Role.STAFF).isEmpty()) {
            return;
        }
        try {
            Report fixed = reports.resolve(id);
            HttpJson.send(exchange, 200,
                    new MessageResponse("Report " + fixed.id() + " fixed, bin " + fixed.binId() + " is back in order."));
        } catch (ReportException e) {
            // 409 = conflict: the report is not in the state the staff expected
            int status = e.getReason() == ReportException.Reason.ALREADY_RESOLVED ? 409 : 404;
            HttpJson.send(exchange, status, new MessageResponse(e.getMessage()));
        } catch (RuntimeException e) {
            e.printStackTrace();
            HttpJson.send(exchange, 500, new MessageResponse("Internal server error."));
        }
    }

    private void handleSubmit(HttpExchange exchange) throws IOException {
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
