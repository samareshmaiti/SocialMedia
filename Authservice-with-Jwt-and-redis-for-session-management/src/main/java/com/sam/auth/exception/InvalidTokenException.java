package com.sam.auth.exception;

public class InvalidTokenException extends RuntimeException {
    private String errorCode;
    public InvalidTokenException(String message,String errorCode) {
        super(message);
        this.errorCode=errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
