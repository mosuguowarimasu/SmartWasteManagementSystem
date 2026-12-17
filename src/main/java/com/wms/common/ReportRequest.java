package com.wms.common;

/** json body of POST /reports: {"binId":"B103","type":"OVERFLOW","description":"..."}. description can be left out */
public record ReportRequest(String binId, ReportType type, String description) {
}
