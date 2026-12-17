package com.wms.common;

/**
 * one saved report. reporter = login of who sent it, created = "2026-12-17T10:15" server time.
 * resolved = staff marked it fixed. kept in the file instead of deleted, so ids are never reused
 */
public record Report(String id, String binId, ReportType type, String description, String reporter, String created,
                     boolean resolved) {
}
