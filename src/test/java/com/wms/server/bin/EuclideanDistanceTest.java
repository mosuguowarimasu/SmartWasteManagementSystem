package com.wms.server.bin;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EuclideanDistanceTest {

    @Test
    void threeFourFive() {
        assertEquals(5.0, new EuclideanDistance().distance(0, 0, 3, 4), 1e-9);
    }
}
