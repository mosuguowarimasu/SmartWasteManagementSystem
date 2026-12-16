package com.wms.client;

/** server answered, but not with 200. message is the server's text, safe to show to the user */
public class ApiException extends Exception {

    private final int status;

    public ApiException(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
