import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class CsvUserRepositoryTest {

    @TempDir
    Path tempDir;

    private Path usersFile() {
        // Nested folder: the repository must create it itself.
        return tempDir.resolve("data").resolve("users.csv");
    }

    private User user(String login) {
        return new User(login, Role.USER, new byte[]{1, 2, 3}, new byte[]{4, 5, 6});
    }

    @Test
    void createsFileWithHeader() throws Exception {
        new CsvUserRepository(usersFile());

        List<String> lines = Files.readAllLines(usersFile());
        assertEquals(List.of("login,role,salt,hash"), lines);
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
    void findsSecondOfSeveralUsers() {
        CsvUserRepository repository = new CsvUserRepository(usersFile());
        repository.save(user("alex"));
        repository.save(user("maria"));

        assertTrue(repository.findByLogin("maria").isPresent());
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
    void refusesLoginThatBreaksCsvFormat() {
        CsvUserRepository repository = new CsvUserRepository(usersFile());

        assertThrows(IllegalArgumentException.class, () -> repository.save(user("bad,login")));
    }
}
