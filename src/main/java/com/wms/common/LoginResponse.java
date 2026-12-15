package com.wms.common;

/**
 * JSON body of a SUCCESSFUL login.
 */
public record LoginResponse(String login, String role) {
}
