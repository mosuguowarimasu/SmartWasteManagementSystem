package com.wms.common;

/** JSON body of POST /login: {"login":"...","password":"..."}. */
public record LoginRequest(String login, String password) {

    @Override
    public String toString() {
        return "LoginRequest[login=" + login + ", password=***]"; // never print password
    }
}
