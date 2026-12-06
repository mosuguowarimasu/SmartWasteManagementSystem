package com.wms.server.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class RegisterConsoleTest {

    private TestRepo repository;
    private UserService service;

    @BeforeEach
    void setUp() {
        repository = new TestRepo();
        service = new UserService(repository, new PasswordHasher());
    }


    private String run(String input) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        new RegisterConsole(service, new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)), out).run();
        return buffer.toString(StandardCharsets.UTF_8);
    }

    @Test
    void registersUserWhenPasswordsMatch() {
        String output = run("alex\npassw1234\npassw1234\nn\n");

        assertTrue(output.contains("registered"));
        assertTrue(repository.findByLogin("alex").isPresent());
    }

    @Test
    void savesNothingWhenPasswordsDiffer() {
        String output = run("alex\npassw1234\npass122\nn\n");

        assertTrue(output.contains("do not match"));
        assertEquals(0, repository.size());
    }

    @Test
    void showsServiceErrorForInvalidLogin() {
        String output = run("a\npassw1234\npassw1234\nn\n");

        assertTrue(output.contains("Registration failed"));
        assertEquals(0, repository.size());
    }

    @Test
    void canRegisterSeveralUsersInOneSession() {
        String output = run("alex\nsecret123\nsecret123\ny\nmaria\nsecret456\nsecret456\nn\n");

        assertEquals(2, repository.size(), output);
    }

    @Test
    void exitsQuietlyWhenInputEnds() {
        assertDoesNotThrow(() -> run(""));
    }
}
