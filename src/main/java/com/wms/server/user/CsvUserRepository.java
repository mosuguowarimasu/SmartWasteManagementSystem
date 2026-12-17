package com.wms.server.user;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;


public class CsvUserRepository implements UserRepository {

    private static final String HEADER = "login,role,salt,hash";

    private final Path file;

    //constructor checks if there is a csv file

    public CsvUserRepository(Path file) {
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

    @Override
    //synchronised to avoid registrations with identical names
    public synchronized Optional<User> findByLogin(String login) {
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            for (int i = 1; i < lines.size(); i++) {
                String line = lines.get(i);
                if (line.isBlank()) {
                    continue;
                }
                User user = parse(line, i + 1);
                if (user.login().equalsIgnoreCase(login)) {
                    return Optional.of(user);
                }
            }
            return Optional.empty();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read user storage: " + file, e);
        }
    }

    @Override
    //synchronised to avoid registrations with identical names
    public synchronized void save(User user) { //synchronised to prevent
        String login = user.login();
        if (login.contains(",") || login.contains("\n") || login.contains("\r")) {
            throw new IllegalArgumentException("Login contains characters that break the CSV format.");
        }
        try {
            Files.writeString(file, line(user), StandardCharsets.UTF_8, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write user storage: " + file, e);
        }
    }

    @Override
    public synchronized List<User> findAll() {
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            List<User> users = new ArrayList<>();
            for (int i = 1; i < lines.size(); i++) { // line 0 is the header
                if (!lines.get(i).isBlank()) {
                    users.add(parse(lines.get(i), i + 1));
                }
            }
            return users;
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read user storage: " + file, e);
        }
    }

    @Override
    public synchronized boolean updateRole(String login, Role role) {
        List<User> users = findAll();
        for (int i = 0; i < users.size(); i++) {
            User old = users.get(i);
            if (old.login().equalsIgnoreCase(login)) {
                // same salt and hash, so the password stays the same
                users.set(i, new User(old.login(), role, old.salt(), old.passwordHash()));
                writeAll(users);
                return true;
            }
        }
        return false;
    }

    // appending cant change a line, so a role change rewrites the whole file
    private void writeAll(List<User> users) {
        StringBuilder csv = new StringBuilder(HEADER).append('\n');
        for (User user : users) {
            csv.append(line(user));
        }
        try {
            // temp file then swap, same as bins: a crash midway cant leave half a file
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.writeString(temp, csv.toString(), StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot write user storage: " + file, e);
        }
    }

    private static String line(User user) {
        return String.join(",",
                user.login(),
                user.role().name(),
                Base64.getEncoder().encodeToString(user.salt()),
                Base64.getEncoder().encodeToString(user.passwordHash())) + "\n";
    }

    private User parse(String line, int lineNumber) {
        String[] parts = line.split(",", -1);
        if (parts.length != 4) {
            throw new IllegalStateException("Corrupted user file, line " + lineNumber);
        }
        return new User(
                parts[0],
                Role.valueOf(parts[1]),
                Base64.getDecoder().decode(parts[2]),
                Base64.getDecoder().decode(parts[3]));
    }
}
