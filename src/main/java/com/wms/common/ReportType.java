package com.wms.common;

/** what is wrong with a bin. gson turns "DAMAGED" in json into DAMAGED, unknown text into null */
public enum ReportType {
    OVERFLOW,
    DAMAGED,
    MISSING
}
