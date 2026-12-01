package com.sam.auth.exception;

public class InvalidRegisterDataException extends RuntimeException {
    private String message;
    private String errorCode;
    public InvalidRegisterDataException(String message,String errorCode) {
        this.message=message;
        this.errorCode=errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
