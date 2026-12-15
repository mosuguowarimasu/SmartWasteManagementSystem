package com.wms.server.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.wms.common.MessageResponse;
import com.wms.server.bin.BinRepository;
import com.wms.server.user.Role;

import java.io.IOException;

/** handles GET /bins: all bins with fill levels, only for collectors and staff */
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
            if (!"GET".equals(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().set("Allow", "GET");
                HttpJson.send(exchange, 405, new MessageResponse("Use GET."));
                return;
            }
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
    }
}
