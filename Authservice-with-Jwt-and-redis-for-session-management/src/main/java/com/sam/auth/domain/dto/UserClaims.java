package com.sam.auth.domain.dto;

//import com.example.demo.utility.Role;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserClaims {
    private String userId;
    private String email;
    private String userName;
    private String role;
}
