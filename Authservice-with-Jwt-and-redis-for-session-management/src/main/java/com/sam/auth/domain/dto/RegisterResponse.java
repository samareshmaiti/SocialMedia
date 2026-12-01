package com.sam.auth.domain.dto;

//import com.example.demo.utility.Role;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class RegisterResponse {
    private String userId;
    private String fullName;
    private String username;
    private String password;
    private String role;
    private String email;
    private String phoneNo;
    private String address;
}
