package com.wms.common;

/**
 * one fill level from a bin sensor: {"binId":"B103","fillPercent":72}.
 * Integer not int: a missing field becomes null, so the server can answer 400
 */
public record SensorReading(String binId, Integer fillPercent) {
}
