package com.wms.common;

/** json body of PUT /users/{login}/role: {"role":"COLLECTOR"} */
public record ChangeRoleRequest(String role) {
}
