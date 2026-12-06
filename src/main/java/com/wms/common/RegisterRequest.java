package com.wms.common;

/**
 * JSON body of POST /register: {"login":"...","password":"..."}.
 * Lives in "common" because the client will build the same object and the
 * server will read it, so both sides always agree on the field names.
 */
public record RegisterRequest(String login, String password) {

    @Override
    public String toString() {
        // A record prints all fields by default: never let the password reach logs.
        return "RegisterRequest[login=" + login + ", password=***]";
    }
}
