package com.wms.common;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class LocationPointTest {

    @Test
    void findsKnownPoint() {
        LocationPoint point = LocationPoint.find("S2").orElseThrow();

        assertEquals(2, point.floor());
        assertEquals(2, point.x());
        assertEquals(3, point.y());
    }

    @Test
    void unknownPointIsEmpty() {
        assertEquals(Optional.empty(), LocationPoint.find("X9"));
    }
}
