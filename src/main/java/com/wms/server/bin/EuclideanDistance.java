package com.wms.server.bin;

/** straight line on the floor plan, ignores walls */
public class EuclideanDistance implements DistanceMetric {

    @Override
    public double distance(int fromX, int fromY, int toX, int toY) {
        return Math.hypot(toX - fromX, toY - fromY); // sqrt(dx^2 + dy^2)
    }
}
