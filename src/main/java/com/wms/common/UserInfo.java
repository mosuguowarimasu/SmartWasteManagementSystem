package com.wms.common;

/** one row of GET /users. only login and role, salt and hash never leave the server */
public record UserInfo(String login, String role) {
}
