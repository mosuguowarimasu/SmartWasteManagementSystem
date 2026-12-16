package com.wms.server.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.wms.common.MessageResponse;
import com.wms.server.bin.BinRepository;
import com.wms.server.bin.RoutePlanner;
import com.wms.server.user.Role;

import java.io.IOException;

/**
 * GET /route - bins the collector has to empty, in the order to visit them. collectors only.
 * planned again on every request, so it always uses the latest fill levels
 */
public class RouteHandler implements HttpHandler {

    private static final String PATH = "/route";

    private final BinRepository bins;
    private final AuthCheck guard;
    private final RoutePlanner planner;

    public RouteHandler(BinRepository bins, AuthCheck guard, RoutePlanner planner) {
        this.bins = bins;
        this.guard = guard;
        this.planner = planner;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!"GET".equals(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().set("Allow", "GET");
                HttpJson.send(exchange, 405, new MessageResponse("Use GET."));
                return;
            }
            // context also catches /route/anything
            if (!PATH.equals(exchange.getRequestURI().getPath())) {
                HttpJson.send(exchange, 404, new MessageResponse("Not found."));
                return;
            }
            if (guard.check(exchange, Role.COLLECTOR).isEmpty()) {
                return; // guard already answered 401 or 403
            }
            try {
                // same json array of bins as GET /bins, only filtered and in route order
                HttpJson.send(exchange, 200, planner.plan(bins.findAll()));
            } catch (RuntimeException e) {
                e.printStackTrace(); // details only in the server log
                HttpJson.send(exchange, 500, new MessageResponse("Internal server error."));
            }
        }
    }
}
