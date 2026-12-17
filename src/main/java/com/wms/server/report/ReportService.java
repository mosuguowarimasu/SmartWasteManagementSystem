package com.wms.server.report;

import com.wms.common.Report;
import com.wms.common.ReportRequest;
import com.wms.server.bin.BinRepository;

/** checks a report, saves it and changes the bin right away, so it shows up in the route */
public class ReportService {

    public static final int MAX_DESCRIPTION_LENGTH = 500;

    private final ReportRepository reports;
    private final BinRepository bins;

    public ReportService(ReportRepository reports, BinRepository bins) {
        this.reports = reports;
        this.bins = bins;
    }

    public Report submit(String reporter, ReportRequest request) throws ReportException {
        return null; // todo
    }
}
