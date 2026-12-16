package com.wms.server.bin;

import com.wms.common.Bin;

import java.util.List;

/**
 * collection route for a collector: which bins to visit and in what order.
 * floor by floor from the lowest, on every floor start at the stairs and always go to the closest bin left
 */
public class RoutePlanner {

    // from this fill a bin goes into the route
    public static final int COLLECT_FROM_PERCENT = 60;

    private final DistanceMetric metric;

    public RoutePlanner(DistanceMetric metric) {
        this.metric = metric;
    }

    /** bins to collect in visiting order, empty if nothing needs collecting */
    public List<Bin> plan(List<Bin> bins) {
        return List.of(); // todo
    }

    /** full enough or broken/missing */
    static boolean needsCollection(Bin bin) {
        return false; // todo
    }
}
