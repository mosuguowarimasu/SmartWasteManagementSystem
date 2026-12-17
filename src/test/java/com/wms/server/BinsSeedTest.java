package com.wms.server;

import com.wms.common.Bin;
import com.wms.server.bin.CsvBinRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/** checks the starting bins file, a typo there would stop the server on first start */
class BinsSeedTest {

    @TempDir
    Path tempDir;

    // same copy as ServerMain does on first start
    private List<Bin> readSeed() throws Exception {
        Path file = tempDir.resolve("bins.csv");
        try (InputStream seed = BinsSeedTest.class.getResourceAsStream("/bins-seed.csv")) {
            assertNotNull(seed, "bins-seed.csv is missing in resources");
            Files.copy(seed, file);
        }
        return new CsvBinRepository(file).findAll();
    }

    @Test
    void everyFloorHasSixBins() throws Exception {
        List<Bin> bins = readSeed();

        for (int floor = Bin.MIN_FLOOR; floor <= Bin.MAX_FLOOR; floor++) {
            int current = floor;
            assertEquals(6, bins.stream().filter(b -> b.floor() == current).count(), "floor " + floor);
        }
    }

    @Test
    void idsAreUnique() throws Exception {
        List<Bin> bins = readSeed();
        Set<String> ids = bins.stream().map(b -> b.id().toUpperCase()).collect(Collectors.toSet());

        assertEquals(bins.size(), ids.size());
    }

    @Test
    void idsFollowFormat() throws Exception {
        for (Bin bin : readSeed()) {
            assertTrue(Bin.isValidId(bin.id()), bin.id());
        }
    }
}
