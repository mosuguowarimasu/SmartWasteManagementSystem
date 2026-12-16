package com.wms.server.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.wms.common.MessageResponse;
import com.wms.server.bin.BinRepository;
import com.wms.server.user.Role;

import java.io.IOException;

/**
 * one address, the method says what to do:
 * GET /bins - all bins (collectors and staff)
 * POST /bins - add a bin (staff only)
 * DELETE /bins/{id} - delete a bin (staff only)
 */
public class BinsHandler implements HttpHandler {

    private final BinRepository bins;
    private final AuthCheck guard;

    public BinsHandler(BinRepository bins, AuthCheck guard) {
        this.bins = bins;
        this.guard = guard;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            switch (exchange.getRequestMethod()) {
                case "GET" -> handleGet(exchange);
                case "POST" -> handleAdd(exchange);
                case "DELETE" -> handleDelete(exchange);
                default -> {
                    exchange.getResponseHeaders().set("Allow", "GET, POST, DELETE");
                    HttpJson.send(exchange, 405, new MessageResponse("Use GET, POST or DELETE."));
                }
            }
        }
    }

    private void handleGet(HttpExchange exchange) throws IOException {
        if (guard.check(exchange, Role.COLLECTOR, Role.STAFF).isEmpty()) {
            return; // guard already answered 401 or 403
        }
        try {
            // a list becomes a json array: [{"id":"N03",...}, ...]
            HttpJson.send(exchange, 200, bins.findAll());
        } catch (RuntimeException e) {
            e.printStackTrace(); // details only in the server log
            HttpJson.send(exchange, 500, new MessageResponse("Internal server error."));
        }
    }

    private void handleAdd(HttpExchange exchange) throws IOException {
        throw new UnsupportedOperationException("not implemented");
    }

    private void handleDelete(HttpExchange exchange) throws IOException {
        throw new UnsupportedOperationException("not implemented");
    }
}
