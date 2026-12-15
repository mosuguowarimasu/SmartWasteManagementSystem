package com.wms.server.http;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;

/** shared way to answer with json, so new handlers dont copy sendJson */
final class HttpJson {

    private static final Gson GSON = new Gson();

    private HttpJson() {
    }

    static void send(HttpExchange exchange, int status, Object body) throws IOException {
        throw new UnsupportedOperationException("not implemented");
    }
}
