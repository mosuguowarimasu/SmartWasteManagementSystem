package com.wms.server.report;

/** report was not accepted. reason tells the handler which status to send */
public class ReportException extends Exception {

    public enum Reason {
        INVALID,
        BIN_NOT_FOUND,
        REPORT_NOT_FOUND,
        ALREADY_RESOLVED
    }

    private final Reason reason;

    public ReportException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
