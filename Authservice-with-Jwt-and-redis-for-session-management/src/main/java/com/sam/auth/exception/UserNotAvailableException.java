package com.sam.auth.exception;

public class UserNotAvailableException extends Exception{
    private String message;
    private String errorCode;
    public UserNotAvailableException(String message,String status,String errorCode) {
        this.message = message;
        this.errorCode=errorCode;

    }
    public String getErrorCode(){
        return errorCode;
    }
}
