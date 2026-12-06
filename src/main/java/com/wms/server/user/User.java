package com.wms.server.user;

import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;


public final class User {

    private final String login;
    private final Role role;
    private final byte[] salt;
    private final byte[] passwordHash;

    public User(String login, Role role, byte[] salt, byte[] passwordHash) {
        this.login = Objects.requireNonNull(login, "login");
        this.role = Objects.requireNonNull(role, "role");
        this.salt = Objects.requireNonNull(salt, "salt").clone(); // Copies so the caller cannot change arrays afterwards
        this.passwordHash = Objects.requireNonNull(passwordHash, "passwordHash").clone();
    }

    public String login() {
        return login;
    }

    public Role role() {
        return role;
    }

    public byte[] salt() {
        return salt.clone();
    }

    public byte[] passwordHash() {
        return passwordHash.clone();
    }

    @Override
    public int hashCode() {
        int result = Objects.hash(login.toLowerCase(Locale.ROOT), role);
        result = 31 * result + Arrays.hashCode(salt);
        result = 31 * result + Arrays.hashCode(passwordHash);
        return result;
    }

    @Override
    public String toString() {
        return "User{login='" + login + "', role=" + role + "}";
    }
}
