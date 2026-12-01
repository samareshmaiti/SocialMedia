package com.sam.auth.exception;

public class BadRequestException extends Exception{
    private String message;
    private String errorCode;

    public BadRequestException(String message, String message1, String errorCode) {
        this.message = message1;
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
