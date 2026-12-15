package com.wms.common;

/**
 * JSON body of a SUCCESSFUL login.
 * token must be sent back in the authorization header of every next request
 */
public record LoginResponse(String login, String role, String token) {
}
