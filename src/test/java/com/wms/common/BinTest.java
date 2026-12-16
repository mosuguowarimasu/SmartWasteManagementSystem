package com.wms.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BinTest {

    @Test
    void validBinIsCreated() {
        Bin bin = new Bin("N03", "Nexus", BinCondition.GOOD, 34, 1, 10, 20);

        assertEquals("N03", bin.id());
        assertEquals(34, bin.fillPercent());
    }

    @Test
    void emptyAndFullAreAllowed() {
        new Bin("N03", "Nexus", BinCondition.GOOD, 0, 1, 0, 0);
        new Bin("N03", "Nexus", BinCondition.GOOD, 100, 1, 0, 0);
    }

    @Test
    void fillBelowZeroRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Bin("N03", "Nexus", BinCondition.GOOD, -1, 1, 0, 0));
    }

    @Test
    void fillAboveHundredRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Bin("N03", "Nexus", BinCondition.GOOD, 101, 1, 0, 0));
    }

    @Test
    void blankIdRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Bin(" ", "Nexus", BinCondition.GOOD, 10, 1, 0, 0));
    }

    @Test
    void missingLocationRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Bin("N03", null, BinCondition.GOOD, 10, 1, 0, 0));
    }

    @Test
    void missingConditionRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Bin("N03", "Nexus", null, 10, 1, 0, 0));
    }

    // ---- floor ----

    @Test
    void floorIsKept() {
        assertEquals(2, new Bin("B201", "Lecture Hall 2.01", BinCondition.GOOD, 10, 2, 6, 11).floor());
    }

    @Test
    void firstAndLastFloorAllowed() {
        new Bin("B101", "Office 1.01", BinCondition.GOOD, 10, Bin.MIN_FLOOR, 2, 11);
        new Bin("B301", "Computer Lab 3.01", BinCondition.GOOD, 10, Bin.MAX_FLOOR, 6, 11);
    }

    @Test
    void floorBelowFirstRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Bin("B001", "Basement", BinCondition.GOOD, 10, 0, 1, 1));
    }

    @Test
    void floorAboveLastRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Bin("B401", "Roof", BinCondition.GOOD, 10, 4, 1, 1));
    }
}
