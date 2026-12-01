package com.sam.auth.exception;

public class UserAlreayExistsException extends RuntimeException {
    private String message;
    private String responseCode;

    public UserAlreayExistsException(String message, String message1, String responseCode) {
        super(message);
        this.message = message1;
        this.responseCode = responseCode;
    }
}
