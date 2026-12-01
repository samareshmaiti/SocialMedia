package com.sam.auth.exception;

public class InvalidCredentialException extends RuntimeException {
    private String ErrorCode;
    public InvalidCredentialException(String message,String ErrorCode) {
        super(message);
        this.ErrorCode=ErrorCode;
    }

    public String getErrorCode() {
        return ErrorCode;
    }
}
