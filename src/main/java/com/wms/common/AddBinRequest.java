package com.wms.common;

/**
 * json body of POST /bins, sent by staff.
 * floor, x, y are Integer not int: a missing field becomes null, so the server can say "x is missing".
 * condition and fill are not here, the server sets them for a new bin
 */
public record AddBinRequest(String id, String location, Integer floor, Integer x, Integer y) {
}
