package com.wms.server.report;

import com.wms.common.Bin;
import com.wms.common.BinCondition;
import com.wms.common.Report;
import com.wms.common.ReportRequest;
import com.wms.server.bin.BinRepository;
import com.wms.server.report.ReportException.Reason;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/** checks a report, saves it and changes the bin right away, so it shows up in the route */
public class ReportService {

    public static final int MAX_DESCRIPTION_LENGTH = 500;
    private static final String ID_PREFIX = "R";

    private final ReportRepository reports;
    private final BinRepository bins;

    public ReportService(ReportRepository reports, BinRepository bins) {
        this.reports = reports;
        this.bins = bins;
    }

    /** reporter comes from the token, never from the body, so nobody can report as someone else */
    public synchronized Report submit(String reporter, ReportRequest request) throws ReportException {
        if (request == null || request.binId() == null || request.binId().isBlank()) {
            throw new ReportException(Reason.INVALID, "Enter a bin ID.");
        }
        // null also when the json had a type that is not in the enum, e.g. "BROKEN"
        if (request.type() == null) {
            throw new ReportException(Reason.INVALID, "Choose what is wrong: OVERFLOW, DAMAGED or MISSING.");
        }
        String description = request.description() == null ? "" : request.description().trim();
        if (description.length() > MAX_DESCRIPTION_LENGTH) {
            throw new ReportException(Reason.INVALID,
                    "Description must be at most " + MAX_DESCRIPTION_LENGTH + " characters.");
        }

        Optional<Bin> found = bins.findById(request.binId().trim());
        if (found.isEmpty()) {
            throw new ReportException(Reason.BIN_NOT_FOUND, "Bin " + request.binId().trim() + " not found.");
        }
        Bin bin = found.get();

        // change the bin first: route and nearest bin see the problem immediately
        bins.save(switch (request.type()) {
            case OVERFLOW -> withState(bin, bin.condition(), 100);
            case DAMAGED -> withState(bin, BinCondition.DAMAGED, bin.fillPercent());
            case MISSING -> withState(bin, BinCondition.MISSING, bin.fillPercent());
        });

        String created = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES).toString();
        Report report = new Report(nextId(), bin.id(), request.type(), description, reporter, created, false);
        reports.add(report);
        return report;
    }

    /** reports staff still has to deal with, oldest first */
    public List<Report> openReports() {
        return reports.findAll().stream().filter(report -> !report.resolved()).toList();
    }

    /** staff marked the report fixed: report leaves the list and the bin is put right */
    public synchronized Report resolve(String id) throws ReportException {
        Report report = reports.findAll().stream()
                .filter(r -> r.id().equalsIgnoreCase(id))
                .findFirst()
                .orElseThrow(() -> new ReportException(Reason.REPORT_NOT_FOUND, "Report " + id + " not found."));
        if (report.resolved()) {
            // two staff pressed mark fixed at the same time, or an old list
            throw new ReportException(Reason.ALREADY_RESOLVED, "Report " + report.id() + " is already fixed.");
        }

        // undo what the report did. bin may be deleted by now, then only the report is closed
        Optional<Bin> found = bins.findById(report.binId());
        if (found.isPresent()) {
            Bin bin = found.get();
            bins.save(switch (report.type()) {
                case OVERFLOW -> withState(bin, bin.condition(), 0); // rubbish taken away
                case DAMAGED, MISSING -> withState(bin, BinCondition.GOOD, bin.fillPercent()); // repaired or replaced
            });
        }

        Report fixed = new Report(report.id(), report.binId(), report.type(), report.description(),
                report.reporter(), report.created(), true);
        reports.update(fixed);
        return fixed;
    }

    private static Bin withState(Bin bin, BinCondition condition, int fillPercent) {
        return new Bin(bin.id(), bin.location(), condition, fillPercent, bin.floor(), bin.x(), bin.y());
    }

    // R1, R2, ... one more than the biggest number used so far
    private String nextId() {
        List<Report> all = reports.findAll();
        int max = 0;
        for (Report report : all) {
            try {
                max = Math.max(max, Integer.parseInt(report.id().substring(ID_PREFIX.length())));
            } catch (RuntimeException ignored) { // id in another format, skip it
            }
        }
        return ID_PREFIX + (max + 1);
    }
}
