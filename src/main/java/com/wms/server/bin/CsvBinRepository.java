package com.wms.server.bin;

import com.wms.common.Bin;
import com.wms.common.BinCondition;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** bins in a csv file: id,location,condition,fillPercent,floor,x,y */
public class CsvBinRepository implements BinRepository {

    public static final String HEADER = "id,location,condition,fillPercent,floor,x,y";
    private static final int COLUMNS = 7;

    private final Path file;

    public CsvBinRepository(Path file) {
        this.file = file;
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            if (Files.notExists(file)) {
                Files.writeString(file, HEADER + "\n", StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot initialise csv: " + file, e);
        }
    }

    // synchronized: sensor updates and reads come from different threads
    @Override
    public synchronized List<Bin> findAll() {
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            List<Bin> bins = new ArrayList<>();
            for (int i = 1; i < lines.size(); i++) { // line 0 is the header
                if (!lines.get(i).isBlank()) {
                    bins.add(parse(lines.get(i), i + 1));
                }
            }
            return bins;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read bin storage: " + file, e);
        }
    }

    @Override
    public synchronized Optional<Bin> findById(String id) {
        return findAll().stream()
                .filter(bin -> bin.id().equalsIgnoreCase(id))
                .findFirst();
    }

    @Override
    public synchronized void save(Bin bin) {
        checkCsvSafe(bin.id());
        checkCsvSafe(bin.location());

        List<Bin> bins = findAll();
        boolean replaced = false;
        for (int i = 0; i < bins.size(); i++) {
            if (bins.get(i).id().equalsIgnoreCase(bin.id())) {
                bins.set(i, bin);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            bins.add(bin);
        }
        writeAll(bins);
    }

    // check and write in one synchronized method, so two requests cant add the same id
    @Override
    public synchronized boolean add(Bin bin) {
        checkCsvSafe(bin.id());
        checkCsvSafe(bin.location());

        if (findById(bin.id()).isPresent()) {
            return false;
        }
        List<Bin> bins = findAll();
        bins.add(bin);
        writeAll(bins);
        return true;
    }

    @Override
    public synchronized boolean delete(String id) {
        List<Bin> bins = findAll();
        boolean removed = bins.removeIf(bin -> bin.id().equalsIgnoreCase(id));
        if (removed) {
            writeAll(bins); // nothing removed = file stays untouched
        }
        return removed;
    }

    private void writeAll(List<Bin> bins) {
        StringBuilder csv = new StringBuilder(HEADER).append('\n');
        for (Bin bin : bins) {
            csv.append(String.join(",",
                    bin.id(),
                    bin.location(),
                    bin.condition().name(),
                    String.valueOf(bin.fillPercent()),
                    String.valueOf(bin.floor()),
                    String.valueOf(bin.x()),
                    String.valueOf(bin.y()))).append('\n');
        }
        try {
            // write to a temp file first, then swap: a crash midway cant leave half a file
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, csv.toString(), StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write bin storage: " + file, e);
        }
    }

    private static void checkCsvSafe(String value) {
        if (value.contains(",") || value.contains("\n") || value.contains("\r")) {
            throw new IllegalArgumentException("Commas and line breaks are not allowed: " + value);
        }
    }

    private Bin parse(String line, int lineNumber) {
        String[] parts = line.split(",", -1);
        if (parts.length != COLUMNS) {
            throw new IllegalStateException("Corrupted bin file, line " + lineNumber);
        }
        try {
            return new Bin(
                    parts[0].trim(),
                    parts[1].trim(),
                    BinCondition.valueOf(parts[2].trim()),
                    Integer.parseInt(parts[3].trim()),
                    Integer.parseInt(parts[4].trim()),
                    Integer.parseInt(parts[5].trim()),
                    Integer.parseInt(parts[6].trim()));
        } catch (IllegalArgumentException e) { // also catches bad numbers and unknown conditions
            throw new IllegalStateException("Corrupted bin file, line " + lineNumber + ": " + e.getMessage(), e);
        }
    }
}
