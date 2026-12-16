package com.wms.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BinTest {

    @Test
    void validBinIsCreated() {
        Bin bin = new Bin("N03", "Nexus", BinCondition.GOOD, 34, 10, 20);

        assertEquals("N03", bin.id());
        assertEquals(34, bin.fillPercent());
    }

    @Test
    void emptyAndFullAreAllowed() {
        new Bin("N03", "Nexus", BinCondition.GOOD, 0, 0, 0);
        new Bin("N03", "Nexus", BinCondition.GOOD, 100, 0, 0);
    }

    @Test
    void fillBelowZeroRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Bin("N03", "Nexus", BinCondition.GOOD, -1, 0, 0));
    }

    @Test
    void fillAboveHundredRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Bin("N03", "Nexus", BinCondition.GOOD, 101, 0, 0));
    }

    @Test
    void blankIdRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Bin(" ", "Nexus", BinCondition.GOOD, 10, 0, 0));
    }

    @Test
    void missingLocationRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Bin("N03", null, BinCondition.GOOD, 10, 0, 0));
    }

    @Test
    void missingConditionRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new Bin("N03", "Nexus", null, 10, 0, 0));
    }
}
