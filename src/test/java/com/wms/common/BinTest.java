package com.wms.common;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class BinTest {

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

    // ---- floor ----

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

    // ---- id format ----

    @ParameterizedTest
    @ValueSource(strings = {"B101", "N305"})
    void idFormatAccepted(String id) {
        assertTrue(Bin.isValidId(id));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"N05", "B1011", "b101", "BB10", "B 01", "B10/"})
    void idFormatRejected(String id) {
        assertFalse(Bin.isValidId(id));
    }
}
