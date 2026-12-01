package com.sam.auth.domain.models;

import com.sam.auth.domain.dto.UserClaims;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class LoginResponse {
    private String accessToken;
    private String refreshToken;
    private String tokenType;
    private long expiresIn;
    private long issuedAt;
    private long expiresAt;
    private String scope;
    private String sessionId;
    private UserClaims user;
}
