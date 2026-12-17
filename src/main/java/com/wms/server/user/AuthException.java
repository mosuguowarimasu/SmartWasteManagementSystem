package com.wms.server.user;


public class AuthException extends Exception {

    public enum Reason {
        // registration
        INVALID_LOGIN,
        INVALID_PASSWORD,
        LOGIN_TAKEN,
        // login
        MISSING_CREDENTIALS,
        INVALID_CREDENTIALS,
        // permissions
        USER_NOT_FOUND,
        OWN_ROLE
    }

    private final Reason reason;

    public AuthException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
