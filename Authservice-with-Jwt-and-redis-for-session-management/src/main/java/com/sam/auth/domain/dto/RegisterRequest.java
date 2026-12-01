package com.sam.auth.domain.dto;


import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterRequest {
    private String fullName;
    private String username;
    private String password;
    private String role;
    private String email;
    private String phoneNo;
    private String address;
}
