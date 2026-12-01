package com.sam.auth.exception;

public class ForbiddenException extends Exception {
    private String message;
    private String erroCode;

    public ForbiddenException(String message,String errorCode){
        this.message=message;
        this.erroCode=errorCode;
    }


    public String getErroCode() {
        return erroCode;
    }
}
