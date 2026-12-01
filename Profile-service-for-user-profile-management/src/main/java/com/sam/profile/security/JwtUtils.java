
package com.sam.profile.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

@Component
public class JwtUtils {

    @Value("${jwt.public-key-location}")
    private Resource publicKeyResource;

    @Value("${jwt.issuer}")
    private String issuer;

    @Value("${jwt.token-type-claim}")
    private String tokenTypeClaim;

    @Value("${jwt.access-token-type}")
    private String accessTokenType;

    private PublicKey publicKey;

    @PostConstruct
    public void initializeKey() {
        try {
            String pem;

            try (InputStream input = publicKeyResource.getInputStream()) {
                pem = new String(
                        input.readAllBytes(),
                        StandardCharsets.UTF_8
                );
            }

            String encoded = pem
                    .replace("-----BEGIN PUBLIC KEY-----", "")
                    .replace("-----END PUBLIC KEY-----", "")
                    .replaceAll("\\s", "");

            byte[] keyBytes = Base64.getDecoder().decode(encoded);

            publicKey = KeyFactory.getInstance("RSA")
                    .generatePublic(new X509EncodedKeySpec(keyBytes));

        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to load JWT public key", exception
            );
        }
    }

    public Claims parseAndValidateAccessToken(String token) {

        if (token == null || token.isBlank()) {
            throw new JwtException("JWT cannot be empty");
        }

        Claims claims = Jwts.parser()
                .verifyWith(publicKey)
                .requireIssuer(issuer)
                .clockSkewSeconds(30)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        String actualTokenType = claims.get(
                tokenTypeClaim,
                String.class
        );

        if (!accessTokenType.equals(actualTokenType)) {
            throw new JwtException("Invalid access token type");
        }

        return claims;
    }
    public String getUsernameFromToken(String token) {
        return parseAndValidateAccessToken(token).getSubject();
    }

    // Get role from token
    public String getRoleFromToken(String token) {
        return parseAndValidateAccessToken(token).get("roles").toString();
    }
    public String getEmailFromToken(String token) {
        return parseAndValidateAccessToken(token).get("email").toString();
    }

}
