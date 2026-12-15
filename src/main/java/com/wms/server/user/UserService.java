package com.wms.server.user;

import com.wms.server.user.AuthException.Reason;

import java.util.Optional;
import java.util.regex.Pattern;


public class UserService {


    private static final Pattern LOGIN_PATTERN = Pattern.compile("[A-Za-z0-9_.-]{3,16}");
    private static final int MIN_PASSWORD_LEN = 8;
    private static final int MAX_PASSWORD_LEN = 128;
    private final UserRepository repository;
    private final PasswordHasher hasher;

    public UserService(UserRepository repository, PasswordHasher hasher) {
        this.repository = repository;
        this.hasher = hasher;
    }
    public User login(String login, String password) throws AuthException {
        throw new UnsupportedOperationException("login is not implemented yet");
    }

    public synchronized User register(String login, String password) throws AuthException {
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


    private void validatePassword(String password) throws AuthException {
        if (password == null || password.length() < MIN_PASSWORD_LEN || password.length() > MAX_PASSWORD_LEN) {
            throw new AuthException(Reason.INVALID_PASSWORD,
                    "Password must be " + MIN_PASSWORD_LEN + "-" + MAX_PASSWORD_LEN + " characters long.");
        }
    }
}
