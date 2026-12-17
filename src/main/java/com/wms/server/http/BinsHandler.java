package com.wms.server.http;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.wms.common.AddBinRequest;
import com.wms.common.Bin;
import com.wms.common.BinCondition;
import com.wms.common.MessageResponse;
import com.wms.server.bin.BinRepository;
import com.wms.server.user.Role;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

/**
 * one address, the method says what to do:
 * GET /bins - all bins (collectors and staff)
 * POST /bins - add a bin (staff only)
 * DELETE /bins/{id} - delete a bin (staff only)
 * POST /bins/{id}/empty - collector emptied the bin, fill goes back to 0 (collectors only)
 */
public class BinsHandler implements HttpHandler {

    private static final String BASE_PATH = "/bins";
    private static final String EMPTY_SUFFIX = "/empty";
    private static final int MAX_BODY_BYTES = 4096;
    private static final int MAX_LOCATION_LENGTH = 50;
    private static final int MAX_COORDINATE = 10_000; // metres, much bigger than any campus

    private final BinRepository bins;
    private final AuthCheck guard;
    private final Gson gson = new Gson();

    public BinsHandler(BinRepository bins, AuthCheck guard) {
        this.bins = bins;
        this.guard = guard;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            switch (exchange.getRequestMethod()) {
                case "GET" -> handleGet(exchange);
                // POST /bins adds, POST /bins/{id}/empty empties
                case "POST" -> {
                    if (isBasePath(exchange)) {
                        handleAdd(exchange);
                    } else {
                        handleEmpty(exchange);
                    }
                }
                case "DELETE" -> handleDelete(exchange);
                default -> {
                    exchange.getResponseHeaders().set("Allow", "GET, POST, DELETE");
                    HttpJson.send(exchange, 405, new MessageResponse("Use GET, POST or DELETE."));
                }
            }
        }
    }

    private void handleGet(HttpExchange exchange) throws IOException {
        if (!isBasePath(exchange)) {
            HttpJson.send(exchange, 404, new MessageResponse("Not found."));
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

    private void handleAdd(HttpExchange exchange) throws IOException {
        if (!isBasePath(exchange)) {
            HttpJson.send(exchange, 404, new MessageResponse("Not found."));
            return;
        }
        if (guard.check(exchange, Role.STAFF).isEmpty()) {
            return;
        }

        // same body reading as in register/login: limit size, then parse
        byte[] bodyBytes = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (bodyBytes.length > MAX_BODY_BYTES) {
            HttpJson.send(exchange, 413, new MessageResponse("Request body is too large."));
            return;
        }
        AddBinRequest request;
        try {
            request = gson.fromJson(new String(bodyBytes, StandardCharsets.UTF_8), AddBinRequest.class);
        } catch (JsonParseException e) { // also "x":"ten"
            HttpJson.send(exchange, 400, new MessageResponse("Request body is not valid JSON."));
            return;
        }
        if (request == null) {
            HttpJson.send(exchange, 400, new MessageResponse("Request body is empty."));
            return;
        }

        String error = validate(request);
        if (error != null) {
            HttpJson.send(exchange, 400, new MessageResponse(error));
            return;
        }

        String id = normalizeId(request.id());
        try {
            // new bin is empty and fine, the sensors change it later
            Bin bin = new Bin(id, request.location().trim(), BinCondition.GOOD, 0,
                    request.floor(), request.x(), request.y());
            if (bins.add(bin)) {
                HttpJson.send(exchange, 201, new MessageResponse("Bin " + id + " added."));
            } else {
                HttpJson.send(exchange, 409, new MessageResponse("Bin " + id + " already exists."));
            }
        } catch (IllegalArgumentException e) { // Bin or csv refused the data, e.g. comma in location
            HttpJson.send(exchange, 400, new MessageResponse(e.getMessage()));
        } catch (RuntimeException e) {
            e.printStackTrace();
            HttpJson.send(exchange, 500, new MessageResponse("Internal server error."));
        }
    }

    private void handleDelete(HttpExchange exchange) throws IOException {
        // getPath() of "/bins/N05" is "/bins/N05", the id is what comes after "/bins/"
        String path = exchange.getRequestURI().getPath();
        String id = path.startsWith(BASE_PATH + "/") ? path.substring(BASE_PATH.length() + 1) : "";

        if (guard.check(exchange, Role.STAFF).isEmpty()) {
            return;
        }
        if (id.isEmpty()) {
            HttpJson.send(exchange, 400, new MessageResponse("Put the bin id in the address: /bins/{id}."));
            return;
        }
        try {
            if (bins.delete(id)) {
                HttpJson.send(exchange, 200, new MessageResponse("Bin " + id + " deleted."));
            } else {
                HttpJson.send(exchange, 404, new MessageResponse("Bin " + id + " not found."));
            }
        } catch (RuntimeException e) {
            e.printStackTrace();
            HttpJson.send(exchange, 500, new MessageResponse("Internal server error."));
        }
    }

    private void handleEmpty(HttpExchange exchange) throws IOException {
        // "/bins/B103/empty" -> "B103"
        String path = exchange.getRequestURI().getPath();
        // length check: "/bins/empty" and "/bins//empty" have no id
        if (!path.startsWith(BASE_PATH + "/") || !path.endsWith(EMPTY_SUFFIX)
                || path.length() <= (BASE_PATH + "/" + EMPTY_SUFFIX).length()) {
            HttpJson.send(exchange, 404, new MessageResponse("Not found."));
            return;
        }
        String id = path.substring(BASE_PATH.length() + 1, path.length() - EMPTY_SUFFIX.length());

        if (guard.check(exchange, Role.COLLECTOR).isEmpty()) {
            return;
        }
        try {
            Optional<Bin> found = bins.findById(id);
            if (found.isEmpty()) {
                HttpJson.send(exchange, 404, new MessageResponse("Bin " + id + " not found."));
                return;
            }
            Bin old = found.get();
            // emptied or swapped for a new one, so it is also back in good condition
            bins.save(new Bin(old.id(), old.location(), BinCondition.GOOD, 0, old.floor(), old.x(), old.y()));
            HttpJson.send(exchange, 200, new MessageResponse("Bin " + old.id() + " emptied."));
        } catch (RuntimeException e) {
            e.printStackTrace();
            HttpJson.send(exchange, 500, new MessageResponse("Internal server error."));
        }
    }

    /** null = request is fine, otherwise the message for the user */
    private static String validate(AddBinRequest request) {
        // letter + digits only, so the id is safe in the address (/bins/B101) and in the csv
        if (!Bin.isValidId(normalizeId(request.id()))) {
            return Bin.ID_RULE;
        }
        if (request.location() == null || request.location().isBlank()) {
            return "Enter a location.";
        }
        if (request.location().trim().length() > MAX_LOCATION_LENGTH) {
            return "Location must be at most " + MAX_LOCATION_LENGTH + " characters.";
        }
        if (request.floor() == null) {
            return "Enter a floor.";
        }
        if (request.floor() < Bin.MIN_FLOOR || request.floor() > Bin.MAX_FLOOR) {
            return "Floor must be between " + Bin.MIN_FLOOR + " and " + Bin.MAX_FLOOR + ".";
        }
        if (request.x() == null || request.y() == null) {
            return "Enter both coordinates.";
        }
        if (request.x() < 0 || request.y() < 0 || request.x() > MAX_COORDINATE || request.y() > MAX_COORDINATE) {
            return "Coordinates must be between 0 and " + MAX_COORDINATE + ".";
        }
        return null;
    }

    // "b101 " is taken as B101, ids in the seed are upper case
    private static String normalizeId(String id) {
        return id == null ? null : id.trim().toUpperCase(Locale.ROOT);
    }

    // context "/bins" also catches "/bins/anything", so check the exact path
    private static boolean isBasePath(HttpExchange exchange) {
        return BASE_PATH.equals(exchange.getRequestURI().getPath());
    }
}
