package com.wms.server.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.wms.common.LocationPoint;
import com.wms.common.MessageResponse;
import com.wms.server.bin.BinRepository;
import com.wms.server.bin.NearestBinFinder;
import com.wms.server.user.Role;

import java.io.IOException;
import java.net.URI;
import java.util.Optional;

/**
 * GET /bins/nearest?point=S1 - up to 3 bins that can be used now, closest to the point first.
 * every logged in role can ask. own context, the server sends /bins/nearest here and not to BinsHandler
 * because it picks the context with the longest matching start of the path
 */
public class NearestBinHandler implements HttpHandler {

    private static final String PATH = "/bins/nearest";
    private static final String POINT_PARAM = "point";

    private final BinRepository bins;
    private final AuthCheck guard;
    private final NearestBinFinder finder;

    public NearestBinHandler(BinRepository bins, AuthCheck guard, NearestBinFinder finder) {
        this.bins = bins;
        this.guard = guard;
        this.finder = finder;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            if (!"GET".equals(exchange.getRequestMethod())) {
                exchange.getResponseHeaders().set("Allow", "GET");
                HttpJson.send(exchange, 405, new MessageResponse("Use GET."));
                return;
            }
            // context also catches /bins/nearest/anything
            if (!PATH.equals(exchange.getRequestURI().getPath())) {
                HttpJson.send(exchange, 404, new MessageResponse("Not found."));
                return;
            }
            if (guard.check(exchange, Role.USER, Role.COLLECTOR, Role.STAFF).isEmpty()) {
                return; // guard already answered 401 or 403
            }

            String pointId = queryParam(exchange.getRequestURI(), POINT_PARAM);
            if (pointId == null || pointId.isBlank()) {
                HttpJson.send(exchange, 400, new MessageResponse("Choose where you are."));
                return;
            }
            Optional<LocationPoint> point = LocationPoint.find(pointId);
            if (point.isEmpty()) {
                HttpJson.send(exchange, 400, new MessageResponse("Unknown location point."));
                return;
            }

            try {
                HttpJson.send(exchange, 200, finder.find(point.get(), bins.findAll()));
            } catch (RuntimeException e) {
                e.printStackTrace(); // details only in the server log
                HttpJson.send(exchange, 500, new MessageResponse("Internal server error."));
            }
        }
    }

    /**
     * value of one parameter from "?a=1&point=S1", null if it is not there.
     * getQuery() gives the part after "?" already decoded (%20 -> space)
     */
    private static String queryParam(URI uri, String name) {
        String query = uri.getQuery();
        if (query == null) {
            return null;
        }
        for (String pair : query.split("&")) {
            int eq = pair.indexOf('=');
            if (eq > 0 && pair.substring(0, eq).equals(name)) {
                return pair.substring(eq + 1);
            }
        }
        return null;
    }
}
