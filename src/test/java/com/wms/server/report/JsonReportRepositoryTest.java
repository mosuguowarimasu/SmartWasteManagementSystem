package com.wms.server.report;

import com.wms.common.Report;
import com.wms.common.ReportType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JsonReportRepositoryTest {

    @TempDir
    Path tempDir;

    @Test
    void noFileMeansNoReports() {
        assertEquals(List.of(), new JsonReportRepository(tempDir.resolve("reports.json")).findAll());
    }

    @Test
    void reportsSurviveRestartEvenWithCommasAndLineBreaks() {
        Path file = tempDir.resolve("reports.json");
        Report first = new Report("R1", "B103", ReportType.OVERFLOW, "full again, smells bad\nplease empty before 2pm",
                "winston12", "2026-12-17T10:15", false);
        Report second = new Report("R2", "B201", ReportType.DAMAGED, "", "staff", "2026-12-17T10:20", false);

        JsonReportRepository repository = new JsonReportRepository(file);
        repository.add(first);
        repository.add(second);

        // new object = like a server restart, it can only know what is in the file
        assertEquals(List.of(first, second), new JsonReportRepository(file).findAll());
    }

    @Test
    void updateReplacesReportWithSameId() {
        JsonReportRepository repository = new JsonReportRepository(tempDir.resolve("reports.json"));
        Report open = new Report("R1", "B103", ReportType.OVERFLOW, "", "winston12", "2026-12-17T10:15", false);
        repository.add(open);
        Report fixed = new Report("R1", "B103", ReportType.OVERFLOW, "", "winston12", "2026-12-17T10:15", true);

        assertTrue(repository.update(fixed));
        assertEquals(List.of(fixed), repository.findAll());
        assertFalse(repository.update(new Report("R9", "B103", ReportType.OVERFLOW, "", "x", "", true)));
    }
}
