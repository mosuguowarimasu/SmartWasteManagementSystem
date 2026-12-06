package com.wms.server.user;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    void samePasswordAndSaltGiveSameHash() {
        byte[] salt = hasher.generateSalt();
        assertArrayEquals(hasher.hash("passw1234", salt), hasher.hash("passw1234", salt));
    }

    @Test
    void differentSaltGivesDifferentHash() {
        byte[] hash1 = hasher.hash("passw1234", hasher.generateSalt());
        byte[] hash2 = hasher.hash("passw1234", hasher.generateSalt());
        assertFalse(java.util.Arrays.equals(hash1, hash2));
    }

    @Test
    void generatedSaltsAreRandomAndNotEmpty() {
        byte[] salt1 = hasher.generateSalt();
        byte[] salt2 = hasher.generateSalt();
        assertEquals(16, salt1.length);
        assertFalse(java.util.Arrays.equals(salt1, salt2));
    }

    @Test
    void verifyAcceptsCorrectPassword() {
        byte[] salt = hasher.generateSalt();
        byte[] hash = hasher.hash("passw1234", salt);
        assertTrue(hasher.verify("passw1234", salt, hash));
    }

    @Test
    void verifyRejectsWrongPassword() {
        byte[] salt = hasher.generateSalt();
        byte[] hash = hasher.hash("passw1234", salt);
        assertFalse(hasher.verify("pass124", salt, hash));
    }
}
