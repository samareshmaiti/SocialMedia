
package com.sam.auth.security;

import com.sam.auth.exception.AuthKeyException;
import com.sam.auth.utility.Constants;
import io.jsonwebtoken.*;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

import static com.sam.auth.utility.Constants.token_type_claim;

@Component
@Slf4j
public class JwtUtils {

    @Value("${jwt.private-key-location}")
    private Resource privateKeyResource;

    @Value("${jwt.public-key-location}")
    private Resource publicKeyResource;

    @Value("${jwt.expiration}")
    private String authExpiration;

    @Value("${jwt.issuer}")
    private String issuer;

    @Value("${jwt.audiance}")
    private String audiance;

    @Value("${jwt.auth-token-ttl}")
    private Duration authTtl;

    @Value("${jwt.refresh-token-ttl}")
    private Duration refreshTtl;

    private PrivateKey privateKey;

    private PublicKey publicKey;

    // Load RSA keys during application startup
    @PostConstruct
    private void initializeKeys() {

        try {
            privateKey = loadPrivateKey(privateKeyResource);
            publicKey = loadPublicKey(publicKeyResource);

        } catch (Exception exception) {
            throw new AuthKeyException(
                    "Unable to load JWT RSA keys: " + exception.getMessage()
            );
        }
    }

    // Load RSA private key (PKCS#8 format)
    private PrivateKey loadPrivateKey(Resource resource) throws Exception {

        String pem;

        try (InputStream input = resource.getInputStream()) {
            pem = new String(
                    input.readAllBytes(),
                    StandardCharsets.UTF_8
            );
        }

        String encoded = pem
                .replace("-----BEGIN PRIVATE KEY-----", "")
                .replace("-----END PRIVATE KEY-----", "")
                .replaceAll("\\s", "");

        byte[] keyBytes = Base64.getDecoder().decode(encoded);

        return KeyFactory.getInstance("RSA")
                .generatePrivate(new PKCS8EncodedKeySpec(keyBytes));
    }

    // Load RSA public key (X.509 format)
    private PublicKey loadPublicKey(Resource resource) throws Exception {

        String pem;

        try (InputStream input = resource.getInputStream()) {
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

        return KeyFactory.getInstance("RSA")
                .generatePublic(new X509EncodedKeySpec(keyBytes));
    }

    // Returns RSA private key for signing
    private PrivateKey getSigningKey() {

        if (privateKey == null) {
            throw new AuthKeyException("JWT private key is not initialized");
        }

        return privateKey;
    }

    // Returns RSA public key for verification
    private PublicKey getVerificationKey() {

        if (publicKey == null) {
            throw new AuthKeyException("JWT public key is not initialized");
        }

        return publicKey;
    }

    // Generate access token
    public String generateAuthToken(String username, String role) {

        log.info("Generating access token");

        Instant time = Instant.now();
        Instant expirationTime = time.plus(authTtl);

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(username)
                .issuer(issuer)
                //.audience().add(audiance).and()
                .issuedAt(Date.from(time))
                .notBefore(Date.from(time))
                .expiration(Date.from(expirationTime))
                .claim("roles", role)
                //.claim("email",email)
                .claim(token_type_claim, Constants.token_type_access)
                .signWith(getSigningKey(), Jwts.SIG.RS256)
                .compact();
    }

    // Generate refresh token
    public String generateRefreshToken(String username, String sessionID) {

        log.info("Generating refresh token");

        Instant time = Instant.now();
        Instant expirationTime = time.plus(refreshTtl);

        return Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(username)
                .issuer(issuer)
                //.audience().add(audiance).and()
                .issuedAt(Date.from(time))
                .notBefore(Date.from(time))
                .expiration(Date.from(expirationTime))
                .claim("sessionId", sessionID)
                .claim(token_type_claim, Constants.token_type_refresh)
                .signWith(getSigningKey(), Jwts.SIG.RS256)
                .compact();
    }


    public Claims parseAndValidateClaims(String token, String expectedTokenType) {
        if (token == null || token.isBlank()) {
            throw new JwtException("Token is missing");
        }

        Claims claims = Jwts.parser()
                .verifyWith(getVerificationKey())
                .requireIssuer(issuer)
                .clockSkewSeconds(30)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        String actualTokenType = claims.get(token_type_claim, String.class);

        if (!expectedTokenType.equals(actualTokenType)) {
            throw new JwtException("Invalid token type");
        }
       // log.info("The email is attached to the token for the user {} and value is {}",getUsernameFromToken(token),getEmailFromToken(token));
        return claims;
    }

    public boolean validateAuthToken(String token) {
        try {
            parseAndValidateClaims(token, Constants.token_type_access);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    public boolean validateRefreshToken(String token) {
        try {
            parseAndValidateClaims(token, Constants.token_type_refresh);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }


    public Duration getAuthTtl() {
        return authTtl;
    }

    public Duration getRefreshTtl() {
        return refreshTtl;
    }

    // Get username from token
    public String getUsernameFromToken(String token) {
        return parseClaims(token).getSubject();
    }

    // Get role from token
    public String getRoleFromToken(String token) {
        return parseClaims(token).get("roles").toString();
    }
    //get email from token
//    public String getEmailFromToken(String token){
//        return parseClaims(token).get("email").toString();
//    }
    // Get token ID
    public String gettokenId(String token) {
        return parseClaims(token).getId();
    }

    // Parse and verify JWT using RSA public key
    private Claims parseClaims(String token) {

        if (token == null || token.isBlank()) {
            throw new JwtException("JWT token is missing or blank");
        }

        return Jwts.parser()
                .verifyWith(getVerificationKey())
                .requireIssuer(issuer)
                .clockSkewSeconds(30)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }


}
