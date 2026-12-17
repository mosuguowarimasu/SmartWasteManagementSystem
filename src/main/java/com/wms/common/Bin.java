package com.wms.common;

import java.util.regex.Pattern;

/**
 * one collection point
 * floor = 1-3, x, y = metres on the plan of that floor, (0,0) is the bottom-left corner.
 * shared by server and client, travels as json
 */
public record Bin(String id, String location, BinCondition condition, int fillPercent, int floor, int x, int y) {

    // building has 3 floors, see floorplans in the report
    public static final int MIN_FLOOR = 1;
    public static final int MAX_FLOOR = 3;

    // one format for new bins, same as in the seed file
    private static final Pattern ID_FORMAT = Pattern.compile("[A-Z][0-9]{3}");
    public static final String ID_RULE = "Bin ID must be one capital letter and three digits, e.g. B101.";

    /** checked when a bin is added, not in the constructor, so bins already saved still load */
    public static boolean isValidId(String id) {
        return id != null && ID_FORMAT.matcher(id).matches();
    }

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
        if (floor < MIN_FLOOR || floor > MAX_FLOOR) {
            throw new IllegalArgumentException("Floor must be " + MIN_FLOOR + "-" + MAX_FLOOR + ", got " + floor);
        }
    }
}
