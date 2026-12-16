package com.wms.server.bin;

import com.wms.common.Bin;
import com.wms.common.BinCondition;
import com.wms.common.LocationPoint;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * collection route for a collector: which bins to visit and in what order.
 * floor by floor from the lowest, on every floor start at the stairs and always go to the closest bin left
 * (greedy nearest neighbour: not always the shortest possible, but fast and easy to follow)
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
        List<Bin> route = new ArrayList<>();
        for (int floor = Bin.MIN_FLOOR; floor <= Bin.MAX_FLOOR; floor++) {
            int current = floor; // lambda needs a final variable
            // sorted by id so a tie in distance always ends the same way
            List<Bin> left = new ArrayList<>(bins.stream()
                    .filter(bin -> bin.floor() == current && needsCollection(bin))
                    .sorted(Comparator.comparing(Bin::id))
                    .toList());
            if (left.isEmpty()) {
                continue; // nothing on this floor, it doesnt show up
            }

            LocationPoint stairs = stairsOn(floor);
            int x = stairs.x();
            int y = stairs.y();
            while (!left.isEmpty()) {
                Bin next = closest(left, x, y);
                route.add(next);
                left.remove(next);
                // next step is measured from where the collector stands now
                x = next.x();
                y = next.y();
            }
        }
        return route;
    }

    /** full enough or broken/missing */
    static boolean needsCollection(Bin bin) {
        return bin.fillPercent() >= COLLECT_FROM_PERCENT || bin.condition() != BinCondition.GOOD;
    }

    // first one wins a tie, list is sorted by id
    private Bin closest(List<Bin> bins, int x, int y) {
        Bin best = bins.get(0);
        double bestDistance = metric.distance(x, y, best.x(), best.y());
        for (Bin bin : bins) {
            double distance = metric.distance(x, y, bin.x(), bin.y());
            if (distance < bestDistance) {
                best = bin;
                bestDistance = distance;
            }
        }
        return best;
    }

    // stairs ids are S1, S2, S3 in LocationPoint
    private static LocationPoint stairsOn(int floor) {
        return LocationPoint.find("S" + floor)
                .orElseThrow(() -> new IllegalStateException("No stairs on floor " + floor));
    }
}
