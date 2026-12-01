package com.sam.auth.domain.dto;

//import com.example.demo.utility.Role;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginRequest {
    private String username;
    private String password;
    private String role;
}
