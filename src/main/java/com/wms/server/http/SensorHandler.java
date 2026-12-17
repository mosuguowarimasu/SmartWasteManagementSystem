package com.wms.server.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.wms.common.MessageResponse;
import com.wms.server.bin.BinRepository;

import java.io.IOException;

/**
 * door for bin sensors, needs the device key instead of a login:
 * GET /sensor/readings - current fill of every bin
 * POST /sensor/readings - new fill of one bin, body {"binId":"B103","fillPercent":72}
 */
public class SensorHandler implements HttpHandler {

    private final BinRepository bins;
    private final String key;

    public SensorHandler(BinRepository bins, String key) {
        this.bins = bins;
        this.key = key;
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            HttpJson.send(exchange, 501, new MessageResponse("Not implemented yet.")); // todo
        }
    }
}
