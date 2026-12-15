package com.wms.common;

/**
 * one collection point (general, plastic and paper containers stand together).
 * x, y = metres on a simple campus plan, used to count distances.
 * shared by server and client, travels as json
 */
public record Bin(String id, String location, BinCondition condition, int fillPercent, int x, int y) {

    // runs on every new Bin, also when gson reads one from json
    public Bin {
        throw new UnsupportedOperationException("not implemented");
    }
}
