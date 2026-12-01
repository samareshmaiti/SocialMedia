package com.sam.auth.exception;

public class UserAlreadyExistsException extends Exception{
    private String message;
    private String errorCode;
    public UserAlreadyExistsException(String message,String status,String errorCode) {
        this.message = message;
        this.errorCode=errorCode;

    }

    public UserAlreadyExistsException(String emailIsAlreadyRegistered) {
    }

    public String getErrorCode(){
        return errorCode;
    }
}
