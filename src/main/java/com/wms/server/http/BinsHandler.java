package com.wms.server.http;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.wms.server.bin.BinRepository;

import java.io.IOException;

/** handles GET /bins: all bins with fill levels, only for collectors and staff */
public class BinsHandler implements HttpHandler {

    public BinsHandler(BinRepository bins, AuthCheck guard) {
    }

    @Override
    public void handle(HttpExchange exchange) throws IOException {
        throw new UnsupportedOperationException("not implemented");
    }
}
