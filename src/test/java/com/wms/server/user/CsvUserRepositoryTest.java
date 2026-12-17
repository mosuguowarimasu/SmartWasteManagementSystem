package com.wms.server.user;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CsvUserRepositoryTest {

    @TempDir
    Path tempDir;

    private Path usersFile() {
        return tempDir.resolve("data").resolve("users.csv");
    }

    private User user(String login) {
        return new User(login, Role.USER, new byte[]{1, 2, 3}, new byte[]{4, 5, 6});
    }

    @Test
    void savedUserCanBeFoundWithAllFields() {
        CsvUserRepository repository = new CsvUserRepository(usersFile());
        repository.save(user("alex"));

        Optional<User> found = repository.findByLogin("alex");

        assertTrue(found.isPresent());
        assertEquals(Role.USER, found.get().role());
        assertArrayEquals(new byte[]{1, 2, 3}, found.get().salt());
        assertArrayEquals(new byte[]{4, 5, 6}, found.get().passwordHash());
    }

    @Test
    void findIgnoresCase() {
        CsvUserRepository repository = new CsvUserRepository(usersFile());
        repository.save(user("Alex"));

        assertTrue(repository.findByLogin("aLEX").isPresent());
    }

    @Test
    void returnsEmptyForUnknownLogin() {
        CsvUserRepository repository = new CsvUserRepository(usersFile());

        assertTrue(repository.findByLogin("nobody").isEmpty());
    }

    @Test
    void dataSurvivesRestart() {
        new CsvUserRepository(usersFile()).save(user("alex"));

        CsvUserRepository afterRestart = new CsvUserRepository(usersFile());

        assertTrue(afterRestart.findByLogin("alex").isPresent());
    }

    @Test
    void findAllReturnsEveryUser() {
        CsvUserRepository repository = new CsvUserRepository(usersFile());
        repository.save(user("alex"));
        repository.save(user("winston12"));

        assertEquals(List.of("alex", "winston12"), repository.findAll().stream().map(User::login).toList());
    }

    @Test
    void updateRoleChangesOnlyRoleAndSurvivesRestart() {
        CsvUserRepository repository = new CsvUserRepository(usersFile());
        repository.save(user("alex"));
        repository.save(user("winston12"));

        assertTrue(repository.updateRole("WINSTON12", Role.COLLECTOR));

        CsvUserRepository afterRestart = new CsvUserRepository(usersFile());
        User winston = afterRestart.findByLogin("winston12").orElseThrow();
        assertEquals(Role.COLLECTOR, winston.role());
        assertArrayEquals(new byte[]{4, 5, 6}, winston.passwordHash()); // password still works
        assertEquals(Role.USER, afterRestart.findByLogin("alex").orElseThrow().role());
        assertEquals(2, afterRestart.findAll().size()); // replaced, not added
    }

    @Test
    void updateRoleOfUnknownLoginIsFalse() {
        CsvUserRepository repository = new CsvUserRepository(usersFile());

        assertFalse(repository.updateRole("nobody", Role.STAFF));
    }

    @Test
    void refusesLoginThatBreaksCsvFormat() {
        CsvUserRepository repository = new CsvUserRepository(usersFile());

        assertThrows(IllegalArgumentException.class, () -> repository.save(user("bad,login")));
    }
}
