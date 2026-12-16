package com.wms.server.bin;

import com.wms.common.Bin;
import com.wms.common.BinCondition;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CsvBinRepositoryTest {

    @TempDir
    Path tempDir;

    private Path file() {
        return tempDir.resolve("bins.csv");
    }

    private void writeFile(String... lines) throws Exception {
        Files.writeString(file(), String.join("\n", lines) + "\n", StandardCharsets.UTF_8);
    }

    // ---- reading ----

    @Test
    void newFileGetsHeaderAndHasNoBins() throws Exception {
        CsvBinRepository repo = new CsvBinRepository(file());

        assertTrue(repo.findAll().isEmpty());
        assertEquals(CsvBinRepository.HEADER, Files.readAllLines(file()).getFirst());
    }

    @Test
    void createsMissingFolder() {
        CsvBinRepository repo = new CsvBinRepository(tempDir.resolve("data").resolve("bins.csv"));

        assertTrue(repo.findAll().isEmpty());
    }

    @Test
    void readsBinsFromExistingFile() throws Exception {
        writeFile(CsvBinRepository.HEADER,
                "N03,Nexus,GOOD,34,1,10,20",
                "B15,Kitchen_2,DAMAGED,89,2,150,40");

        List<Bin> bins = new CsvBinRepository(file()).findAll();

        assertEquals(List.of(
                new Bin("N03", "Nexus", BinCondition.GOOD, 34, 1, 10, 20),
                new Bin("B15", "Kitchen_2", BinCondition.DAMAGED, 89, 2, 150, 40)), bins);
    }

    @Test
    void skipsBlankLines() throws Exception {
        writeFile(CsvBinRepository.HEADER, "", "N03,Nexus,GOOD,34,1,10,20", "  ");

        assertEquals(1, new CsvBinRepository(file()).findAll().size());
    }

    @Test
    void locationWithSpacesIsKept() throws Exception {
        writeFile(CsvBinRepository.HEADER, "O06,IT desk,GOOD,86,1,5,5");

        assertEquals("IT desk", new CsvBinRepository(file()).findAll().getFirst().location());
    }

    @Test
    void findByIdIgnoresCase() throws Exception {
        writeFile(CsvBinRepository.HEADER, "N03,Nexus,GOOD,34,1,10,20");

        assertEquals("Nexus", new CsvBinRepository(file()).findById("n03").orElseThrow().location());
    }

    @Test
    void findByUnknownIdIsEmpty() throws Exception {
        writeFile(CsvBinRepository.HEADER, "N03,Nexus,GOOD,34,1,10,20");

        assertTrue(new CsvBinRepository(file()).findById("X99").isEmpty());
    }

    // ---- broken file ----

    @Test
    void wrongNumberOfColumnsThrowsWithLineNumber() throws Exception {
        writeFile(CsvBinRepository.HEADER, "N03,Nexus,GOOD,34,1,10,20", "B15,Kitchen,GOOD,89");

        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> new CsvBinRepository(file()).findAll());
        assertTrue(e.getMessage().contains("line 3"));
    }

    @Test
    void unknownConditionThrows() throws Exception {
        writeFile(CsvBinRepository.HEADER, "N03,Nexus,BROKEN,34,1,10,20");

        assertThrows(IllegalStateException.class, () -> new CsvBinRepository(file()).findAll());
    }

    @Test
    void notANumberThrows() throws Exception {
        writeFile(CsvBinRepository.HEADER, "N03,Nexus,GOOD,full,1,10,20");

        assertThrows(IllegalStateException.class, () -> new CsvBinRepository(file()).findAll());
    }

    @Test
    void fillOutOfRangeThrows() throws Exception {
        writeFile(CsvBinRepository.HEADER, "N03,Nexus,GOOD,150,1,10,20");

        assertThrows(IllegalStateException.class, () -> new CsvBinRepository(file()).findAll());
    }

    @Test
    void oldFileWithoutFloorThrows() throws Exception {
        // format before floors were added: id,location,condition,fillPercent,x,y
        writeFile("id,location,condition,fillPercent,x,y", "N03,Nexus,GOOD,34,10,20");

        assertThrows(IllegalStateException.class, () -> new CsvBinRepository(file()).findAll());
    }

    @Test
    void floorOutOfRangeThrows() throws Exception {
        writeFile(CsvBinRepository.HEADER, "N03,Nexus,GOOD,34,7,10,20");

        assertThrows(IllegalStateException.class, () -> new CsvBinRepository(file()).findAll());
    }

    // ---- saving ----

    @Test
    void savedBinIsReadByNewRepository() {
        new CsvBinRepository(file()).save(new Bin("N03", "Nexus", BinCondition.GOOD, 34, 1, 10, 20));

        // new object = read from disk, not from memory
        assertEquals(List.of(new Bin("N03", "Nexus", BinCondition.GOOD, 34, 1, 10, 20)),
                new CsvBinRepository(file()).findAll());
    }

    @Test
    void savingSameIdReplacesBin() {
        CsvBinRepository repo = new CsvBinRepository(file());
        repo.save(new Bin("N03", "Nexus", BinCondition.GOOD, 34, 1, 10, 20));
        repo.save(new Bin("N04", "Nexus_small", BinCondition.GOOD, 20, 1, 12, 20));

        repo.save(new Bin("N03", "Nexus", BinCondition.GOOD, 90, 1, 10, 20));

        assertEquals(2, repo.findAll().size());
        assertEquals(90, repo.findById("N03").orElseThrow().fillPercent());
        assertEquals("N03", repo.findAll().getFirst().id()); // order is kept
    }

    @Test
    void floorIsSavedAndReadBack() {
        new CsvBinRepository(file()).save(new Bin("B305", "Group Study 3.04", BinCondition.GOOD, 0, 3, 15, 1));

        assertEquals(3, new CsvBinRepository(file()).findById("B305").orElseThrow().floor());
    }

    @Test
    void commaInLocationRejected() {
        CsvBinRepository repo = new CsvBinRepository(file());

        assertThrows(IllegalArgumentException.class,
                () -> repo.save(new Bin("N03", "Nexus, floor 2", BinCondition.GOOD, 34, 1, 10, 20)));
    }

    @Test
    void newLineInIdRejected() {
        CsvBinRepository repo = new CsvBinRepository(file());

        assertThrows(IllegalArgumentException.class,
                () -> repo.save(new Bin("N03\nX", "Nexus", BinCondition.GOOD, 34, 1, 10, 20)));
    }

    // ---- adding ----

    @Test
    void addedBinIsReadByNewRepository() {
        assertTrue(new CsvBinRepository(file()).add(new Bin("N05", "Nexus", BinCondition.GOOD, 0, 1, 10, 20)));

        assertEquals(List.of(new Bin("N05", "Nexus", BinCondition.GOOD, 0, 1, 10, 20)),
                new CsvBinRepository(file()).findAll());
    }

    @Test
    void addingTakenIdReturnsFalseAndKeepsOldBin() {
        CsvBinRepository repo = new CsvBinRepository(file());
        repo.add(new Bin("N05", "Nexus", BinCondition.GOOD, 40, 1, 10, 20));

        assertFalse(repo.add(new Bin("n05", "Kitchen", BinCondition.GOOD, 0, 1, 1, 1))); // other case = same id

        assertEquals(List.of(new Bin("N05", "Nexus", BinCondition.GOOD, 40, 1, 10, 20)), repo.findAll());
    }

    @Test
    void addingCommaInLocationRejected() {
        CsvBinRepository repo = new CsvBinRepository(file());

        assertThrows(IllegalArgumentException.class,
                () -> repo.add(new Bin("N05", "Nexus, floor 2", BinCondition.GOOD, 0, 1, 10, 20)));
        assertTrue(repo.findAll().isEmpty());
    }

    // ---- deleting ----

    @Test
    void deletedBinIsGoneForNewRepository() {
        CsvBinRepository repo = new CsvBinRepository(file());
        repo.add(new Bin("N05", "Nexus", BinCondition.GOOD, 0, 1, 10, 20));

        assertTrue(repo.delete("N05"));

        assertTrue(new CsvBinRepository(file()).findAll().isEmpty());
    }

    @Test
    void deleteIgnoresCase() {
        CsvBinRepository repo = new CsvBinRepository(file());
        repo.add(new Bin("N05", "Nexus", BinCondition.GOOD, 0, 1, 10, 20));

        assertTrue(repo.delete("n05"));
        assertTrue(repo.findById("N05").isEmpty());
    }

    @Test
    void deleteUnknownIdReturnsFalse() {
        CsvBinRepository repo = new CsvBinRepository(file());
        repo.add(new Bin("N05", "Nexus", BinCondition.GOOD, 0, 1, 10, 20));

        assertFalse(repo.delete("X99"));
        assertEquals(1, repo.findAll().size());
    }

    @Test
    void deleteKeepsOtherBinsInOrder() {
        CsvBinRepository repo = new CsvBinRepository(file());
        Bin first = new Bin("A01", "Atrium", BinCondition.GOOD, 0, 1, 1, 1);
        Bin middle = new Bin("B02", "Library", BinCondition.GOOD, 0, 1, 2, 2);
        Bin last = new Bin("C03", "Gym", BinCondition.GOOD, 0, 1, 3, 3);
        repo.add(first);
        repo.add(middle);
        repo.add(last);

        repo.delete("B02");

        assertEquals(List.of(first, last), repo.findAll());
    }
}
