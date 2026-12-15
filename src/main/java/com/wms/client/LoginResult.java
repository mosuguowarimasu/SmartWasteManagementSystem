package com.wms.client;

/** Outcome of a login attempt: either login + role (success) or an error message. */
public record LoginResult(String message, String login, String role) {

    static LoginResult success(String login, String role) {
        return new LoginResult(null, login, role);
    }

    static LoginResult failure(String message) {
        return new LoginResult(message, null, null);
    }

    public boolean isSuccess() {
        return login != null;
    }
}
