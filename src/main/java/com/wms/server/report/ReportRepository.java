package com.wms.server.report;

import com.wms.common.Report;

import java.util.List;

/** where reports are kept. interface like BinRepository, so storage can be swapped */
public interface ReportRepository {

    List<Report> findAll();

    void add(Report report);
}
