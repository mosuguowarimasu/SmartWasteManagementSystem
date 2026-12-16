package com.wms.server.bin;

import com.wms.common.Bin;
import com.wms.common.BinCondition;
import com.wms.common.LocationPoint;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class NearestBinFinderTest {

    private static final LocationPoint STAIRS_1 = new LocationPoint("S1", "Stairs (floor 1)", 1, 2, 3);
    private static final LocationPoint STAIRS_2 = new LocationPoint("S2", "Stairs (floor 2)", 2, 2, 3);

    private final NearestBinFinder finder = new NearestBinFinder(new EuclideanDistance());

    private static Bin bin(String id, int floor, int x, int y) {
        return new Bin(id, "Room " + id, BinCondition.GOOD, 10, floor, x, y);
    }

    private static List<String> ids(List<Bin> bins) {
        return bins.stream().map(Bin::id).toList();
    }

    @Test
    void eightyPercentIsFull() {
        assertTrue(NearestBinFinder.isAvailable(new Bin("A", "Room", BinCondition.GOOD, 79, 1, 0, 0)));
        assertFalse(NearestBinFinder.isAvailable(new Bin("A", "Room", BinCondition.GOOD, 80, 1, 0, 0)));
    }

    @Test
    void fullAndBrokenBinsSkipped() {
        List<Bin> bins = List.of(
                new Bin("FULL", "Cafe", BinCondition.GOOD, 91, 1, 2, 4),
                new Bin("BROKEN", "Corridor", BinCondition.DAMAGED, 10, 1, 2, 3),
                bin("OK", 1, 20, 11));

        assertEquals(List.of("OK"), ids(finder.find(STAIRS_1, bins)));
    }

    @Test
    void sameFloorClosestFirst() {
        List<Bin> bins = List.of(bin("FAR", 1, 20, 11), bin("NEAR", 1, 1, 8), bin("MID", 1, 8, 11));

        assertEquals(List.of("NEAR", "MID", "FAR"), ids(finder.find(STAIRS_1, bins)));
    }

    @Test
    void ownFloorBeforeCloserBinUpstairs() {
        // B2 is right above the stairs, but it is another floor
        List<Bin> bins = List.of(bin("B2", 2, 2, 3), bin("B1", 1, 20, 11));

        assertEquals(List.of("B1", "B2"), ids(finder.find(STAIRS_1, bins)));
    }

    @Test
    void oneFloorAwayBeforeTwoFloorsAway() {
        List<Bin> bins = List.of(bin("B3", 3, 2, 3), bin("B2", 2, 20, 11));

        assertEquals(List.of("B2", "B3"), ids(finder.find(STAIRS_1, bins)));
    }

    @Test
    void sameFloorsAwayLowerFloorFirst() {
        // from floor 2 both floors are one away, floor 1 wins even if it is further on the plan
        List<Bin> bins = List.of(bin("B3", 3, 2, 3), bin("B1", 1, 20, 11));

        assertEquals(List.of("B1", "B3"), ids(finder.find(STAIRS_2, bins)));
    }

    @Test
    void atMostThreeBins() {
        List<Bin> bins = List.of(bin("A", 1, 1, 1), bin("B", 1, 2, 2), bin("C", 1, 3, 3), bin("D", 1, 4, 4));

        assertEquals(NearestBinFinder.RESULT_LIMIT, finder.find(STAIRS_1, bins).size());
    }

    @Test
    void usesGivenMetric() {
        // fake metric: bigger x = closer. shows the finder really asks the metric
        NearestBinFinder reversed = new NearestBinFinder((fromX, fromY, toX, toY) -> -toX);
        List<Bin> bins = List.of(bin("LEFT", 1, 1, 3), bin("RIGHT", 1, 20, 3));

        assertEquals(List.of("RIGHT", "LEFT"), ids(reversed.find(STAIRS_1, bins)));
    }
}
