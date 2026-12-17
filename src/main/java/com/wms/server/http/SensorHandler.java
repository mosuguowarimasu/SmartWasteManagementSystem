package com.wms.server.http;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.wms.common.Bin;
import com.wms.common.MessageResponse;
import com.wms.common.SensorConfig;
import com.wms.common.SensorReading;
import com.wms.server.bin.BinRepository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Optional;

/**
 * door for bin sensors, needs the device key instead of a login:
 * GET /sensor/readings - current fill of every bin
 * POST /sensor/readings - new fill of one bin, body {"binId":"B103","fillPercent":72}
 */
public class SensorHandler implements HttpHandler {

    private static final String PATH = "/sensor/readings";
    private static final int MAX_BODY_BYTES = 1024;

    private final BinRepository bins;
    private final byte[] key;
    private final Gson gson = new Gson();

    public SensorHandler(BinRepository bins, String key) {
        this.bins = bins;
        this.key = key.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            // context "/sensor" also catches "/sensor/anything"
            if (!PATH.equals(exchange.getRequestURI().getPath())) {
                HttpJson.send(exchange, 404, new MessageResponse("Not found."));
                return;
            }
            if (!hasValidKey(exchange)) {
                HttpJson.send(exchange, 401, new MessageResponse("Unknown sensor."));
                return;
            }
            try {
                switch (exchange.getRequestMethod()) {
                    case "GET" -> handleReadAll(exchange);
                    case "POST" -> handleReading(exchange);
                    default -> {
                        exchange.getResponseHeaders().set("Allow", "GET, POST");
                        HttpJson.send(exchange, 405, new MessageResponse("Use GET or POST."));
                    }
                }
            } catch (RuntimeException e) {
                e.printStackTrace(); // details only in the server log
                HttpJson.send(exchange, 500, new MessageResponse("Internal server error."));
            }
        }
    }

    private void handleReadAll(HttpExchange exchange) throws IOException {
        // only id and fill, a sensor doesnt need locations
        List<SensorReading> readings = bins.findAll().stream()
                .map(bin -> new SensorReading(bin.id(), bin.fillPercent()))
                .toList();
        HttpJson.send(exchange, 200, readings);
    }

    private void handleReading(HttpExchange exchange) throws IOException {
        byte[] bodyBytes = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (bodyBytes.length > MAX_BODY_BYTES) {
            HttpJson.send(exchange, 413, new MessageResponse("Request body is too large."));
            return;
        }
        SensorReading reading;
        try {
            reading = gson.fromJson(new String(bodyBytes, StandardCharsets.UTF_8), SensorReading.class);
        } catch (JsonParseException e) {
            HttpJson.send(exchange, 400, new MessageResponse("Request body is not valid JSON."));
            return;
        }
        if (reading == null || reading.binId() == null || reading.fillPercent() == null
                || reading.fillPercent() < 0 || reading.fillPercent() > 100) {
            HttpJson.send(exchange, 400, new MessageResponse("Reading needs binId and fillPercent 0-100."));
            return;
        }

        Optional<Bin> found = bins.findById(reading.binId());
        if (found.isEmpty()) {
            HttpJson.send(exchange, 404, new MessageResponse("Bin " + reading.binId() + " not found."));
            return;
        }
        Bin old = found.get();
        // sensor measures fill only, condition stays what people reported
        bins.save(new Bin(old.id(), old.location(), old.condition(), reading.fillPercent(),
                old.floor(), old.x(), old.y()));
        HttpJson.send(exchange, 200, new MessageResponse("Bin " + old.id() + " is " + reading.fillPercent() + "% full."));
    }

    private boolean hasValidKey(HttpExchange exchange) {
        String sent = exchange.getRequestHeaders().getFirst(SensorConfig.KEY_HEADER);
        if (sent == null) {
            return false;
        }
        // isEqual takes the same time however many first letters match, so timing doesnt leak the key
        return MessageDigest.isEqual(key, sent.getBytes(StandardCharsets.UTF_8));
    }
}
