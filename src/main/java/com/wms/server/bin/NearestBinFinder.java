package com.wms.server.bin;

import com.wms.common.Bin;
import com.wms.common.LocationPoint;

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
        throw new UnsupportedOperationException("not implemented");
    }

    /** good condition and not full */
    static boolean isAvailable(Bin bin) {
        throw new UnsupportedOperationException("not implemented");
    }
}
