package com.wms.server.report;

import com.wms.common.Bin;
import com.wms.common.BinCondition;
import com.wms.common.Report;
import com.wms.common.ReportRequest;
import com.wms.common.ReportType;
import com.wms.server.bin.CsvBinRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ReportServiceTest {

    @TempDir
    Path tempDir;

    private CsvBinRepository bins;
    private JsonReportRepository reports;
    private ReportService service;

    @BeforeEach
    void setUp() {
        bins = new CsvBinRepository(tempDir.resolve("bins.csv"));
        bins.add(new Bin("B103", "Room 103", BinCondition.GOOD, 30, 1, 5, 2));
        bins.add(new Bin("B201", "Room 201", BinCondition.GOOD, 40, 2, 3, 4));
        reports = new JsonReportRepository(tempDir.resolve("reports.json"));
        service = new ReportService(reports, bins);
    }

    private Bin bin(String id) {
        return bins.findById(id).orElseThrow();
    }

    @Test
    void overflowMakesBinFullAndSavesReport() throws Exception {
        Report report = service.submit("winston12", new ReportRequest("B103", ReportType.OVERFLOW, "full again"));

        assertEquals(100, bin("B103").fillPercent());
        assertEquals(BinCondition.GOOD, bin("B103").condition());
        assertEquals("R1", report.id());
        assertEquals("winston12", report.reporter());
        assertEquals(List.of(report), reports.findAll());
    }

    @Test
    void damagedAndMissingChangeConditionAndIdsGrow() throws Exception {
        Report first = service.submit("winston12", new ReportRequest("B103", ReportType.DAMAGED, null));
        Report second = service.submit("winston12", new ReportRequest("b201", ReportType.MISSING, null));

        assertEquals(BinCondition.DAMAGED, bin("B103").condition());
        assertEquals(30, bin("B103").fillPercent()); // fill stays as it was
        assertEquals(BinCondition.MISSING, bin("B201").condition());
        assertEquals("R2", second.id());
        assertEquals("B201", second.binId()); // id as it is stored, not as it was typed
        assertEquals("", first.description());
    }

    @Test
    void unknownBinIsNotFoundAndNothingSaved() {
        ReportException e = assertThrows(ReportException.class,
                () -> service.submit("winston12", new ReportRequest("X999", ReportType.OVERFLOW, null)));

        assertEquals(ReportException.Reason.BIN_NOT_FOUND, e.getReason());
        assertEquals(List.of(), reports.findAll());
    }

    @Test
    void invalidRequestsAreRejected() throws Exception {
        String tooLong = "a".repeat(ReportService.MAX_DESCRIPTION_LENGTH + 1);

        for (ReportRequest bad : List.of(
                new ReportRequest(" ", ReportType.OVERFLOW, null),
                new ReportRequest("B103", null, null),
                new ReportRequest("B103", ReportType.OVERFLOW, tooLong))) {
            ReportException e = assertThrows(ReportException.class, () -> service.submit("winston12", bad));
            assertEquals(ReportException.Reason.INVALID, e.getReason());
        }
        assertEquals(30, bin("B103").fillPercent());

        // exactly the limit is still fine
        service.submit("winston12", new ReportRequest("B103", ReportType.OVERFLOW,
                "a".repeat(ReportService.MAX_DESCRIPTION_LENGTH)));
    }
}
