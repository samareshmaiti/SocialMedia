package com.sam.auth.exception;

public class UnAuthorizedUserException extends Exception {
    private String message;
    private String responseCode;

    public UnAuthorizedUserException(String message, String message1, String responseCode) {
        super(message);
        this.message = message1;
        this.responseCode = responseCode;
    }
}
