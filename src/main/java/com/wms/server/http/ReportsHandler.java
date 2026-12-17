package com.wms.server.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.wms.common.MessageResponse;
import com.wms.server.report.ReportService;

import java.io.IOException;

/** POST /reports - any logged in user reports a bin */
public class ReportsHandler implements HttpHandler {

    private final ReportService reports;
    private final AuthCheck guard;

    public ReportsHandler(ReportService reports, AuthCheck guard) {
        this.reports = reports;
        this.guard = guard;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            HttpJson.send(exchange, 501, new MessageResponse("Not implemented yet.")); // todo
        }
    }
}
