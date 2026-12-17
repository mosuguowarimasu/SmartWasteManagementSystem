package com.wms.server.user;

import com.wms.server.user.AuthException.Reason;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;


public class UserService {


    private static final Pattern LOGIN_PATTERN = Pattern.compile("[A-Za-z0-9_.-]{3,16}");
    private static final int MIN_PASSWORD_LEN = 8;
    private static final int MAX_PASSWORD_LEN = 128;
    private static final String INVALID_CREDENTIALS_MESSAGE = "Invalid login or password.";
    // Salt used only to burn time when the login does not exist, see login()
    private static final byte[] DUMMY_SALT = new byte[16];
    private final UserRepository repository;
    private final PasswordHasher hasher;

    public UserService(UserRepository repository, PasswordHasher hasher) {
        this.repository = repository;
        this.hasher = hasher;
    }


    public synchronized User register(String login, String password) throws AuthException {
        validateLogin(login);
        validatePassword(password);

        if (repository.findByLogin(login).isPresent()) {
            throw new AuthException(Reason.LOGIN_TAKEN, "Login is already taken.");
        }

        byte[] salt = hasher.generateSalt();
        byte[] hash = hasher.hash(password, salt);
        User user = new User(login, Role.USER, salt, hash);
        repository.save(user);
        return user;
    }

    /**
     * makes a staff account if this login is free. used on server start so there is always
     * someone who can open staff screens. false = login exists, it is left as it is
     */
    public synchronized boolean createStaffIfMissing(String login, String password) throws AuthException {
        validateLogin(login);
        validatePassword(password);

        if (repository.findByLogin(login).isPresent()) {
            return false;
        }
        byte[] salt = hasher.generateSalt();
        repository.save(new User(login, Role.STAFF, salt, hasher.hash(password, salt)));
        return true;
    }

    /** every user for the permissions screen */
    public List<User> allUsers() {
        return repository.findAll();
    }

    /**
     * staff gives another user a new role. staff cant change their own role,
     * otherwise the last staff could lock everyone out of permissions
     */
    public synchronized void changeRole(String staffLogin, String login, Role role) throws AuthException {
        if (staffLogin.equalsIgnoreCase(login)) {
            throw new AuthException(Reason.OWN_ROLE, "You cannot change your own role.");
        }
        if (!repository.updateRole(login, role)) {
            throw new AuthException(Reason.USER_NOT_FOUND, "User " + login + " not found.");
        }
    }

    /** Returns the user if login and password are right, otherwise throws AuthException. */
    public User login(String login, String password) throws AuthException {
        if (login == null || login.isBlank() || password == null || password.isEmpty()) {
            throw new AuthException(Reason.MISSING_CREDENTIALS, "Enter login and password.");
        }
        // No valid password is longer than the maximum. Refusing early means nobody can make
        // the server spend time hashing a giant string.
        if (password.length() > MAX_PASSWORD_LEN) {
            throw invalidCredentials();
        }

        Optional<User> found = repository.findByLogin(login);
        if (found.isEmpty()) {
            // Hashing is deliberately slow. If we answered instantly for unknown logins, the
            // response time alone would tell an attacker which logins exist. So we spend the
            // same time hashing something useless.
            hasher.hash(password, DUMMY_SALT);
            throw invalidCredentials();
        }

        User user = found.get();
        if (!hasher.verify(password, user.salt(), user.passwordHash())) {
            throw invalidCredentials();
        }
        return user;
    }

    private static AuthException invalidCredentials() {
        // One and the same message for "no such user" and "wrong password"
        return new AuthException(Reason.INVALID_CREDENTIALS, INVALID_CREDENTIALS_MESSAGE);
    }

    private void validateLogin(String login) throws AuthException {
        if (login == null || !LOGIN_PATTERN.matcher(login).matches()) {
            throw new AuthException(Reason.INVALID_LOGIN,
                    "Login must be 3-16 characters: letters, digits, '_', '.' or '-'.");
        }
    }

    private void validatePassword(String password) throws AuthException {
        if (password == null || password.length() < MIN_PASSWORD_LEN || password.length() > MAX_PASSWORD_LEN) {
            throw new AuthException(Reason.INVALID_PASSWORD,
                    "Password must be " + MIN_PASSWORD_LEN + "-" + MAX_PASSWORD_LEN + " characters long.");
        }
    }
}
