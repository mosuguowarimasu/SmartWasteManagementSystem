package com.wms.server.bin;

import com.wms.common.Bin;
import com.wms.common.BinCondition;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RoutePlannerTest {

    private final RoutePlanner planner = new RoutePlanner(new EuclideanDistance());

    // full bin in good condition, stairs are at (2,3) on every floor
    private static Bin full(String id, int floor, int x, int y) {
        return new Bin(id, "Room " + id, BinCondition.GOOD, 90, floor, x, y);
    }

    private static List<String> ids(List<Bin> bins) {
        return bins.stream().map(Bin::id).toList();
    }

    @Test
    void sixtyPercentOrBrokenNeedsCollection() {
        assertFalse(RoutePlanner.needsCollection(new Bin("A", "Room", BinCondition.GOOD, 59, 1, 0, 0)));
        assertTrue(RoutePlanner.needsCollection(new Bin("A", "Room", BinCondition.GOOD, 60, 1, 0, 0)));
        assertTrue(RoutePlanner.needsCollection(new Bin("A", "Room", BinCondition.DAMAGED, 10, 1, 0, 0)));
        assertTrue(RoutePlanner.needsCollection(new Bin("A", "Room", BinCondition.MISSING, 0, 1, 0, 0)));
    }

    @Test
    void onlyBinsThatNeedCollection() {
        List<Bin> bins = List.of(
                full("FULL", 1, 8, 11),
                new Bin("HALF", "Cafe", BinCondition.GOOD, 50, 1, 14, 11),
                new Bin("BROKEN", "Corridor", BinCondition.DAMAGED, 10, 2, 1, 8));

        assertEquals(List.of("FULL", "BROKEN"), ids(planner.plan(bins)));
    }

    @Test
    void nothingToCollectGivesEmptyRoute() {
        assertTrue(planner.plan(List.of(new Bin("A", "Room", BinCondition.GOOD, 10, 1, 5, 5))).isEmpty());
    }

    @Test
    void nextIsClosestToLastBinNotToStairs() {
        // from the stairs: A 4m, C 7m, B 9m. but from A, B is 5m and C 8m
        List<Bin> bins = List.of(full("C", 1, 2, 10), full("B", 1, 11, 3), full("A", 1, 6, 3));

        assertEquals(List.of("A", "B", "C"), ids(planner.plan(bins)));
    }

    @Test
    void lowerFloorFirstAndEveryFloorStartsAtStairs() {
        // if floor 2 started where floor 1 ended (20,11), FAR would be first
        List<Bin> bins = List.of(
                full("FAR", 2, 20, 11), full("NEAR", 2, 2, 5), full("ONE", 1, 20, 11));

        assertEquals(List.of("ONE", "NEAR", "FAR"), ids(planner.plan(bins)));
    }
}
