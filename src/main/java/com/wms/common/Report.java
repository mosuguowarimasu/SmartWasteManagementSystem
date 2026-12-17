package com.wms.common;

/** one saved report. reporter = login of who sent it, created = "2026-12-17T10:15" server time */
public record Report(String id, String binId, ReportType type, String description, String reporter, String created) {
}
