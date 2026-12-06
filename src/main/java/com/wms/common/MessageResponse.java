package com.wms.common;

/** JSON body of every server answer to /register: {"message":"..."}. */
public record MessageResponse(String message) {
}
