package com.wms.client;

/** What the server answered: the HTTP status code and the human-readable message. */
public record ApiResult(int statusCode, String message) {

    /** Any 2xx status (200, 201, ...) means "it worked". */
    public boolean isSuccess() {
        return statusCode >= 200 && statusCode < 300;
    }
}
