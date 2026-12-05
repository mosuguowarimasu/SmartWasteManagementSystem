import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

class UserServiceTest {

    private InMemoryUserRepository repository;
    private PasswordHasher hasher;
    private UserService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryUserRepository();
        hasher = new PasswordHasher();
        service = new UserService(repository, hasher);
    }

    @Test
    void registersValidUserWithRegularRole() throws Exception {
        User user = service.register("alex", "pass123");

        assertEquals("alex", user.login());
        assertEquals(Role.USER, user.role());
        assertTrue(repository.findByLogin("alex").isPresent());
    }

    @Test
    void storesHashInsteadOfPlainPassword() throws Exception {
        User user = service.register("alex", "pass123");

        byte[] plain = "pass123".getBytes(StandardCharsets.UTF_8);
        assertFalse(Arrays.equals(plain, user.passwordHash()));
        assertTrue(hasher.verify("pass123", user.salt(), user.passwordHash()));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"ab", "has space", "semi,colon", "user"})
    void rejectsInvalidLogin(String login) {
        RegistrationException ex = assertThrows(RegistrationException.class,
                () -> service.register(login, "pass123"));

        assertEquals(Reason.INVALID_LOGIN, ex.getReason());
        assertEquals(0, repository.size());
    }

    @Test
    void rejectsTooLongLogin() {
        RegistrationException ex = assertThrows(RegistrationException.class,
                () -> service.register("a".repeat(33), "pass123"));

        assertEquals(Reason.INVALID_LOGIN, ex.getReason());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"short"})
    void rejectsTooShortPassword(String password) {
        RegistrationException ex = assertThrows(RegistrationException.class,
                () -> service.register("alex", password));

        assertEquals(Reason.INVALID_PASSWORD, ex.getReason());
        assertEquals(0, repository.size());
    }

    @Test
    void rejectsTooLongPassword() {
        RegistrationException ex = assertThrows(RegistrationException.class,
                () -> service.register("alex", "a".repeat(129)));

        assertEquals(Reason.INVALID_PASSWORD, ex.getReason());
    }

    @Test
    void rejectsDuplicateLoginIgnoringCase() throws Exception {
        service.register("Alex", "pass123");

        RegistrationException ex = assertThrows(RegistrationException.class,
                () -> service.register("alex", "pass123"));

        assertEquals(Reason.LOGIN_TAKEN, ex.getReason());
        assertEquals(1, repository.size());
    }
}
