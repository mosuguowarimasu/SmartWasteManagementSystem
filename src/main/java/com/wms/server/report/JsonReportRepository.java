package com.wms.server.report;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.wms.common.Report;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/** reports in a json file. json and not csv: description can have commas and line breaks */
public class JsonReportRepository implements ReportRepository {

    // pretty printing so the file can be read by a human
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path file;

    public JsonReportRepository(Path file) {
        this.file = file;
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create folder for " + file, e);
        }
    }

    @Override
    public synchronized List<Report> findAll() {
        if (Files.notExists(file)) {
            return new ArrayList<>(); // no report sent yet
        }
        try {
            // whole file is one json array: [{"id":"R1",...}, ...]
            Report[] reports = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Report[].class);
            return reports == null ? new ArrayList<>() : new ArrayList<>(List.of(reports));
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read report storage: " + file, e);
        } catch (JsonParseException e) {
            throw new IllegalStateException("Corrupted report file: " + file, e);
        }
    }

    @Override
    public synchronized void add(Report report) {
        List<Report> reports = findAll();
        reports.add(report);
        writeAll(reports);
    }

    @Override
    public synchronized boolean update(Report report) {
        List<Report> reports = findAll();
        for (int i = 0; i < reports.size(); i++) {
            if (reports.get(i).id().equalsIgnoreCase(report.id())) {
                reports.set(i, report);
                writeAll(reports);
                return true;
            }
        }
        return false; // nothing found = file stays untouched
    }

    private void writeAll(List<Report> reports) {
        try {
            // same as the csv repositories: temp file first, then swap
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(reports), StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write report storage: " + file, e);
        }
    }
}
