package com.wms.server.user;

import com.wms.server.user.AuthException.Reason;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceTest {

    private TestRepo repository;
    private PasswordHasher hasher;
    private UserService service;

    @BeforeEach
    void setUp() {
        repository = new TestRepo();
        hasher = new PasswordHasher();
        service = new UserService(repository, hasher);
    }

    // ================= registration =================

    @Test
    void registersValidUserWithRegularRole() throws Exception {
        User user = service.register("alex", "passw12344");

        assertEquals("alex", user.login());
        assertEquals(Role.USER, user.role());
        assertTrue(repository.findByLogin("alex").isPresent());
    }

    @Test
    void storesHashInsteadOfPlainPassword() throws Exception {
        User user = service.register("alex", "passw12344");

        byte[] plain = "passw12344".getBytes(StandardCharsets.UTF_8);
        assertFalse(Arrays.equals(plain, user.passwordHash()));
        assertTrue(hasher.verify("passw12344", user.salt(), user.passwordHash()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"ab", "has space", "semi,colon", "юзер"})
    void rejectsInvalidLogin(String login) {
        AuthException ex = assertThrows(AuthException.class,
                () -> service.register(login, "passw12344"));

        assertEquals(Reason.INVALID_LOGIN, ex.getReason());
        assertEquals(0, repository.size());
    }

    @Test
    void rejectsTooLongLogin() {
        AuthException ex = assertThrows(AuthException.class,
                () -> service.register("a".repeat(33), "passw12344"));

        assertEquals(Reason.INVALID_LOGIN, ex.getReason());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"short"})
    void rejectsTooShortPassword(String password) {
        AuthException ex = assertThrows(AuthException.class,
                () -> service.register("alex", password));

        assertEquals(Reason.INVALID_PASSWORD, ex.getReason());
        assertEquals(0, repository.size());
    }

    @Test
    void rejectsTooLongPassword() {
        AuthException ex = assertThrows(AuthException.class,
                () -> service.register("alex", "a".repeat(129)));

        assertEquals(Reason.INVALID_PASSWORD, ex.getReason());
    }

    @Test
    void rejectsDuplicateLoginIgnoringCase() throws Exception {
        service.register("Alex", "passw12344");

        AuthException ex = assertThrows(AuthException.class,
                () -> service.register("alex", "passw12344"));

        assertEquals(Reason.LOGIN_TAKEN, ex.getReason());
        assertEquals(1, repository.size());
    }

    // ================= default staff =================

    @Test
    void createsStaffWhenLoginIsFree() throws Exception {
        assertTrue(service.createStaffIfMissing("staff", "staff1234"));

        assertEquals(Role.STAFF, repository.findByLogin("staff").orElseThrow().role());
    }

    @Test
    void createdStaffCanLogIn() throws Exception {
        service.createStaffIfMissing("staff", "staff1234");

        assertEquals(Role.STAFF, service.login("staff", "staff1234").role());
    }

    @Test
    void existingLoginIsNotChanged() throws Exception {
        service.register("staff", "userpass123"); // somebody took the name before

        assertFalse(service.createStaffIfMissing("staff", "staff1234"));

        assertEquals(Role.USER, repository.findByLogin("staff").orElseThrow().role());
        assertEquals(1, repository.size());
    }

    @Test
    void secondStartDoesNotAddAnotherStaff() throws Exception {
        service.createStaffIfMissing("staff", "staff1234");

        assertFalse(service.createStaffIfMissing("staff", "staff1234"));
        assertEquals(1, repository.size());
    }

    // ================= login =================

    @Nested
    class Login {

        private static final String PASSWORD = "passw12344";

        @BeforeEach
        void registerAlex() throws Exception {
            service.register("alex", PASSWORD);
        }

        // ---- correct data ----

        @Test
        void logsInWithCorrectCredentials() throws Exception {
            User user = service.login("alex", PASSWORD);

            assertEquals("alex", user.login());
            assertEquals(Role.USER, user.role());
        }

        @Test
        void loginIsCaseInsensitiveAndReturnsLoginAsRegistered() throws Exception {
            User user = service.login("ALEX", PASSWORD);

            assertEquals("alex", user.login());
        }

        @Test
        void collectorLogsInWithCollectorRole() throws Exception {
            byte[] salt = hasher.generateSalt();
            repository.save(new User("bob", Role.COLLECTOR, salt, hasher.hash("collect123", salt)));

            assertEquals(Role.COLLECTOR, service.login("bob", "collect123").role());
        }

        // ---- incorrect data ----

        @Test
        void rejectsWrongPassword() {
            AuthException ex = assertThrows(AuthException.class,
                    () -> service.login("alex", "wrongpass1"));

            assertEquals(Reason.INVALID_CREDENTIALS, ex.getReason());
        }

        @Test
        void passwordIsCaseSensitive() {
            AuthException ex = assertThrows(AuthException.class,
                    () -> service.login("alex", PASSWORD.toUpperCase()));

            assertEquals(Reason.INVALID_CREDENTIALS, ex.getReason());
        }

        @Test
        void rejectsPasswordOfAnotherUser() throws Exception {
            service.register("maria", "maria-pass1");

            assertThrows(AuthException.class, () -> service.login("alex", "maria-pass1"));
        }

        @Test
        void rejectsUnknownLogin() {
            AuthException ex = assertThrows(AuthException.class,
                    () -> service.login("nobody", PASSWORD));

            assertEquals(Reason.INVALID_CREDENTIALS, ex.getReason());
        }

        @Test
        void unknownLoginAndWrongPasswordGiveTheSameMessage() {
            AuthException unknownLogin = assertThrows(AuthException.class,
                    () -> service.login("nobody", PASSWORD));
            AuthException wrongPassword = assertThrows(AuthException.class,
                    () -> service.login("alex", "wrongpass1"));

            // otherwise an attacker could find out which logins exist
            assertEquals(unknownLogin.getMessage(), wrongPassword.getMessage());
        }

        @ParameterizedTest
        @NullAndEmptySource
        @ValueSource(strings = {" ", "   "})
        void rejectsMissingLogin(String login) {
            AuthException ex = assertThrows(AuthException.class,
                    () -> service.login(login, PASSWORD));

            assertEquals(Reason.MISSING_CREDENTIALS, ex.getReason());
        }

        @ParameterizedTest
        @NullAndEmptySource
        void rejectsMissingPassword(String password) {
            AuthException ex = assertThrows(AuthException.class,
                    () -> service.login("alex", password));

            assertEquals(Reason.MISSING_CREDENTIALS, ex.getReason());
        }

        @Test
        void rejectsTooLongPassword() {
            AuthException ex = assertThrows(AuthException.class,
                    () -> service.login("alex", "a".repeat(129)));

            assertEquals(Reason.INVALID_CREDENTIALS, ex.getReason());
        }
    }
}
