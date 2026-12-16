package com.wms.server.bin;

/**
 * how far a bin is from a point on the same floor.
 * interface so the straight line can later be swapped for a real walking path (corridors graph)
 */
public interface DistanceMetric {

    double distance(int fromX, int fromY, int toX, int toY);
}
