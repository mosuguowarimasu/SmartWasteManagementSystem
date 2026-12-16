package com.wms.server.bin;

import com.wms.common.Bin;
import com.wms.common.BinCondition;
import com.wms.common.LocationPoint;

import java.util.Comparator;
import java.util.List;

/**
 * finds bins a user can throw rubbish into right now, closest first.
 * own floor first, then other floors by how many floors away, lower floor wins a tie
 */
public class NearestBinFinder {

    // from this fill a bin counts as full
    public static final int FULL_FROM_PERCENT = 80;
    public static final int RESULT_LIMIT = 3;

    private final DistanceMetric metric;

    public NearestBinFinder(DistanceMetric metric) {
        this.metric = metric;
    }

    /** at most RESULT_LIMIT available bins, closest first */
    public List<Bin> find(LocationPoint from, List<Bin> bins) {
        // each rule only matters when the ones before it are equal
        Comparator<Bin> order = Comparator
                .comparingInt((Bin bin) -> Math.abs(bin.floor() - from.floor())) // floors away
                .thenComparingInt(Bin::floor) // same floors away: lower floor first
                .thenComparingDouble(bin -> metric.distance(from.x(), from.y(), bin.x(), bin.y()))
                .thenComparing(Bin::id); // same distance: always the same order

        // stream makes a new list, the given one stays as it was
        return bins.stream()
                .filter(NearestBinFinder::isAvailable)
                .sorted(order)
                .limit(RESULT_LIMIT)
                .toList();
    }

    /** good condition and not full */
    static boolean isAvailable(Bin bin) {
        return bin.condition() == BinCondition.GOOD && bin.fillPercent() < FULL_FROM_PERCENT;
    }
}
