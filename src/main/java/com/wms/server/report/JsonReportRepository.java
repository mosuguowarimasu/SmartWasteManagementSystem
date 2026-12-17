package com.wms.server.report;

import com.wms.common.Report;

import java.nio.file.Path;
import java.util.List;

/** reports in a json file. json and not csv: description can have commas and line breaks */
public class JsonReportRepository implements ReportRepository {

    private final Path file;

    public JsonReportRepository(Path file) {
        this.file = file;
    }

    @Override
    public List<Report> findAll() {
        return List.of(); // todo
    }

    @Override
    public void add(Report report) {
        // todo
    }
}
