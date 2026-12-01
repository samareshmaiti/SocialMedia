package com.sam.auth.exception;

public class InternalServerErrorException extends RuntimeException {
    private String message;
    private String errorCode;
    public InternalServerErrorException(String message,String errorCode) {
       this.message=message;
       this.errorCode=errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
