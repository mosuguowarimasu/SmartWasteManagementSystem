package com.wms.server.user;


public class RegistrationException extends Exception {

    public enum Reason {
        INVALID_LOGIN,
        INVALID_PASSWORD,
        LOGIN_TAKEN
    }

    private final Reason reason;

    public RegistrationException(Reason reason, String message) {
        super(message);
        this.reason = reason;
    }

    public Reason getReason() {
        return reason;
    }
}
