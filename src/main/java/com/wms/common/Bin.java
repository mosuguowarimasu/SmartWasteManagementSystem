package com.wms.common;

/**
 * one collection point
 * x, y = metres on a simple campus plan.
 * shared by server and client, travels as json
 */
public record Bin(String id, String location, BinCondition condition, int fillPercent, int x, int y) {

    // runs on every new Bin, also when gson reads one from json
    public Bin {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Bin id is empty.");
        }
        if (location == null || location.isBlank()) {
            throw new IllegalArgumentException("Bin location is empty.");
        }
        if (condition == null) {
            throw new IllegalArgumentException("Bin condition is missing.");
        }
        if (fillPercent < 0 || fillPercent > 100) {
            throw new IllegalArgumentException("Fill must be 0-100, got " + fillPercent);
        }
    }
}
