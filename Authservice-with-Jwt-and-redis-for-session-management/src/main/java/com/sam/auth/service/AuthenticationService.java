package com.sam.auth.service;

import com.sam.auth.configuration.WelcomeEmailProducer;
import com.sam.auth.domain.dto.PasswordResetRequest;
import com.sam.auth.domain.dto.RegisterRequest;
import com.sam.auth.domain.dto.UserClaims;
import com.sam.auth.domain.kafka.UserRegistrationEvent;
import com.sam.auth.domain.models.LoginResponse;
import com.sam.auth.domain.models.UserDetails;
import com.sam.auth.domain.models.WelcomeEmailEvent;
import com.sam.auth.exception.UserAlreadyExistsException;
import com.sam.auth.repository.UserAuthenticationRepo;
import com.sam.auth.security.JwtUtils;
import com.sam.auth.service.kafka.UserRegistrationOutbox;
import com.sam.auth.utility.Constants;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
//import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.security.SecureRandom;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class AuthenticationService {
    private static final Logger log = LoggerFactory.getLogger(AuthenticationService.class);
    private static final String DEFAULT_SCOPE = "User Scope Verified";
    private static final String ADMIN_SCOPE = "Admin Scope Verified";

    private final AuthenticationManager authenticationManager;
    private final JwtUtils jwtUtils;
    private final RefreshTokenStoreService refreshTokenStore;
    private final UserDetailsService userDetailsService;
    private final UserAuthenticationRepo userRepository;     // <-- Inject
    private final PasswordEncoder passwordEncoder;
    private final EmailService mailService;
    private final UserRegistrationOutbox userRegistrationOutbox;
    private final WelcomeEmailProducer welcomeEmailProducer;
    public AuthenticationService(
            AuthenticationManager authenticationManager,
            JwtUtils jwtUtils,
            RefreshTokenStoreService refreshTokenStore,
            UserDetailsService userDetailsService,
            UserAuthenticationRepo userRepository,
            PasswordEncoder passwordEncoder,
            EmailService mailService,
            UserRegistrationOutbox userRegistrationOutbox,
            WelcomeEmailProducer welcomeEmailProducer
    ) {
        this.authenticationManager = authenticationManager;
        this.jwtUtils = jwtUtils;
        this.refreshTokenStore = refreshTokenStore;
        this.userDetailsService = userDetailsService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.mailService=mailService;
        this.userRegistrationOutbox=userRegistrationOutbox;
        this.welcomeEmailProducer=welcomeEmailProducer;
    }
    @Transactional
    public LoginResponse register(RegisterRequest request) throws UserAlreadyExistsException {
        String normalizedUsername = request.getUsername().trim().toLowerCase();
        String normalizedEmail = request.getEmail() != null
                ? request.getEmail().trim().toLowerCase()
                : null;
        System.out.println("email is" +normalizedEmail);
        if (userRepository.existsByUsername(normalizedUsername)) {
            throw new UserAlreadyExistsException("Username is already taken", HttpStatus.BAD_REQUEST.toString(),"404");
        }
        if (normalizedEmail != null && userRepository.existsByEmail(normalizedEmail)) {
            throw new UserAlreadyExistsException("Email is already registered");
        }

        // Normalize String role (defaults to "ROLE_USER", blocks "ROLE_ADMIN")
        String assignedRole = resolveRegistrationRole(request.getRole());

        UserDetails user = new UserDetails();
        user.setFullName(request.getFullName() != null ? request.getFullName().trim() : null);
        user.setUsername(normalizedUsername);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEmail(normalizedEmail);
        user.setPhoneNo(request.getPhoneNo() != null ? request.getPhoneNo().trim() : null);
        user.setAddress(request.getAddress() != null ? request.getAddress().trim() : null);
        user.setRole(assignedRole);
        user.setCreatedAt(LocalDateTime.now());
        user.setIsActive("true");
        user.setProfileStatus("PENDING");

        UserDetails savedUser=userRepository.save(user);
        UserRegistrationEvent event = new UserRegistrationEvent();

        event.setEventId(UUID.randomUUID());
        event.setUserId(savedUser.getId());
        event.setFullName(savedUser.getFullName());
        event.setUsername(savedUser.getUsername());
        event.setEmail(savedUser.getEmail());
        event.setPhoneNo(savedUser.getPhoneNo());
        event.setAddress(savedUser.getAddress());
        event.setOccurredAt(Instant.now());
        event.setSchemaVersion(1);
        //kafka consumer
        userRegistrationOutbox.enqueue(event);
        //email consumer
       // mailService.sendWelcomeEmail(savedUser.getEmail());
        if (savedUser.getEmail() != null) {
            WelcomeEmailEvent emailEvent = WelcomeEmailEvent.builder()
                    .eventId(UUID.randomUUID())
                    .userId(savedUser.getId())
                    .eventType("USER_REGISTRATION_EMAIL")
                    .email(savedUser.getEmail())
                    .fullName(savedUser.getFullName())
                    .occurredAt(Instant.now())
                    .schemaVersion(1)
                    .build();

            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            welcomeEmailProducer.publish(emailEvent);
                        }
                    }
            );
        }

        UserClaims userClaims = buildUserClaims(savedUser);
        String sessionId = UUID.randomUUID().toString();

        log.info("New user registered: username={}, role={}, sessionId={}", normalizedUsername, assignedRole, sessionId);
        return issueTokensAndBuildResponse(normalizedUsername, assignedRole, sessionId, DEFAULT_SCOPE, userClaims);
    }

    private String resolveRegistrationRole(String rawRole) {
        if (rawRole == null || rawRole.isBlank()) {
            return "ROLE_USER";
        }

        String normalized = rawRole.trim().toUpperCase();
        if (!normalized.startsWith("ROLE_")) {
            normalized = "ROLE_" + normalized;
        }

        // Prevent public self-registration as admin
        if ("ROLE_ADMIN".equals(normalized)) {
            throw new AccessDeniedException("Cannot self-register with ADMIN role");
        }

        return normalized;
    }

    public LoginResponse login(String username, String password) {
        Authentication authentication;
        try {
            UserDetails dbUser = userRepository.findByUsername(
                    username.trim().toLowerCase()
            );

            if (dbUser == null) {
                log.warn("Login diagnostic: user not found");
            } else {
                boolean matches = passwordEncoder.matches(
                        password,
                        dbUser.getPassword()
                );

                log.info("Login diagnostic: user found");
                log.info("Login diagnostic: password matches = {}", matches);
            }
             authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, password));

            log.info("Authentication successful for user: {}", authentication.getName());

        } catch (Exception ex) {
            log.error("Authentication failed. Exception: {}",
                    ex.getClass().getName(), ex);
            throw ex;
        }
        String authenticatedUsername = authentication.getName();
        String role = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("ROLE_USER");

        UserClaims userClaims = buildUserClaims(authenticatedUsername, role);
        String sessionId = UUID.randomUUID().toString();
        log.info("User logged in with sessionId={}", sessionId);
        return issueTokensAndBuildResponse(authenticatedUsername, role, sessionId, DEFAULT_SCOPE, userClaims);
    }


    @Transactional
    public LoginResponse refreshAccessToken(String refreshToken) {

        if (refreshToken == null || refreshToken.isBlank()) {
            throw new JwtException("Refresh token is missing");
        }
        // Verify signature, issuer, expiry and refresh-token type.
        Claims claims = jwtUtils.parseAndValidateClaims(
                refreshToken,
                Constants.token_type_refresh
        );

        String jti = claims.getId();
        String username = claims.getSubject();
        String claimSessionId = claims.get("sessionId", String.class);

        if (jti == null || jti.isBlank()
                || username == null || username.isBlank()
                || claimSessionId == null || claimSessionId.isBlank()) {
            throw new JwtException("Invalid refresh token");
        }

        RefreshTokenStoreService.ConsumeResult result = refreshTokenStore.consumeForRotation(jti);

        String sessionId;
        switch (result) {

            case RefreshTokenStoreService.ConsumeResult.NotFound ignored ->
                    throw new JwtException("Refresh token is expired or revoked");

            case RefreshTokenStoreService.ConsumeResult.Reused reused -> {
                refreshTokenStore.revokeSession(reused.sessionId());
                throw new JwtException("Refresh token reuse detected; session revoked");
            }

            case RefreshTokenStoreService.ConsumeResult.Valid valid -> {

                if (!username.equals(valid.username())
                        || !claimSessionId.equals(valid.sessionId())) {

                    refreshTokenStore.revokeSession(valid.sessionId());
                    throw new JwtException("Refresh token session mismatch");
                }

                sessionId = valid.sessionId();
            }
        }

        // Always resolve the current role, not the role from an old token.
        String currentRole = resolveCurrentRole(username);

        UserClaims userClaims = buildUserClaims(username, currentRole);

        return issueTokensAndBuildResponse(
                username,
                currentRole,
                sessionId,
                DEFAULT_SCOPE,
                userClaims
        );
    }

    public void logout(String accessToken, String refreshToken) {
        if (accessToken != null && !accessToken.isBlank()) {
            try {
                Claims accessClaims = jwtUtils.parseAndValidateClaims(accessToken, Constants.token_type_access);
                refreshTokenStore.revokeAccessToken(
                        accessClaims.getId(),
                        accessClaims.getExpiration().toInstant()
                );
            } catch (JwtException ex) {
                log.debug("Access token not active during logout: {}", ex.getMessage());
            }
        }

        if (refreshToken != null && !refreshToken.isBlank()) {
            try {
                Claims refreshClaims = jwtUtils.parseAndValidateClaims(refreshToken, Constants.token_type_refresh);
                refreshTokenStore.invalidateRefreshToken(refreshClaims.getId());
            } catch (JwtException ex) {
                log.debug("Refresh token not active during logout: {}", ex.getMessage());
            }
        }
    }

    public void logoutAllDevices(String username, String currentAccessToken) {
        refreshTokenStore.revokeAllForUser(username);

        if (currentAccessToken != null && !currentAccessToken.isBlank()) {
            try {
                Claims accessClaims = jwtUtils.parseAndValidateClaims(currentAccessToken, Constants.token_type_access);
                refreshTokenStore.revokeAccessToken(
                        accessClaims.getId(),
                        accessClaims.getExpiration().toInstant()
                );
            } catch (JwtException ex) {
                log.debug("Current access token already invalid during logoutAll: {}", ex.getMessage());
            }
        }
    }

    public void invalidateToken(String token) {
        if (token == null || token.isBlank()) {
            return;
        }

        try {
            Claims accessClaims = jwtUtils.parseAndValidateClaims(token, Constants.token_type_access);
            refreshTokenStore.revokeAccessToken(
                    accessClaims.getId(),
                    accessClaims.getExpiration().toInstant()
            );
            return;
        } catch (JwtException ignored) {
        }

        Claims refreshClaims = jwtUtils.parseAndValidateClaims(token, Constants.token_type_refresh);
        refreshTokenStore.invalidateRefreshToken(refreshClaims.getId());
    }

    @Transactional
    public void resetPassword(PasswordResetRequest passwordResetRequest){
        log.info("Password reset requested for username={}, email={}", passwordResetRequest.getUsername(), passwordResetRequest.getEmail());
        UserDetails user = userRepository.findByUsernameAndEmail(passwordResetRequest.getUsername(), passwordResetRequest.getEmail());
           //if the user can reset directly in app
        String newPassword = passwordResetRequest.getPassword();
        //if a new random password needs to be generated and sent via email
        //String newPassword = generateRandomPassword();
        mailService.sendTempPasswordEmail(user.getEmail(), newPassword);
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        // Here you would typically send the new password to the user's email.
        log.info("Password reset successful for username={}. New password has been sent to the registered email", passwordResetRequest.getUsername());


    }

    private String generateRandomPassword() {
        String allowedChars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*()_+";
        SecureRandom random = new SecureRandom();
        StringBuilder password = new StringBuilder(12);
        for (int i = 0; i < 12; i++) {
            int index = random.nextInt(allowedChars.length());
            password.append(allowedChars.charAt(index));
        }
        return password.toString();
    }

    private LoginResponse issueTokensAndBuildResponse(
            String username,
            String role,
            String sessionId,
            String scope,
            UserClaims userClaims
    ) {
        Instant now = Instant.now();
        Instant accessExpiresAt = now.plus(jwtUtils.getAuthTtl());
       // String email=userRepository.findByUsername(username).getEmail().isEmpty()?"":userRepository.findByUsername(username).getEmail();
        //log.info("the email id of the user is {}" ,email);
        String accessToken = jwtUtils.generateAuthToken(username, role);
        String refreshToken = jwtUtils.generateRefreshToken(username, sessionId);

        String refreshJti = jwtUtils.gettokenId(refreshToken);
        refreshTokenStore.saveRefreshToken(refreshJti, username, sessionId, jwtUtils.getRefreshTtl());

        LoginResponse response = new LoginResponse();
        response.setAccessToken(accessToken);
        response.setRefreshToken(refreshToken);
        response.setTokenType("Bearer");
        response.setExpiresIn(jwtUtils.getAuthTtl().toSeconds());
        response.setIssuedAt(now.toEpochMilli());
        response.setExpiresAt(accessExpiresAt.toEpochMilli());
        response.setScope(scope);
        response.setSessionId(sessionId);
        response.setUser(userClaims);
        return response;
    }

    private String resolveCurrentRole(String username) {
        // Ensures revoked/demoted roles in DB take effect immediately on token refresh
        return userDetailsService.loadUserByUsername(username)
                .getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("ROLE_USER");
    }

    private UserClaims buildUserClaims(UserDetails user) {
        UserClaims claims = new UserClaims();
        claims.setUserId(user.getId() != null ? user.getId().toString() : null);
        claims.setEmail(user.getEmail());
        claims.setUserName(user.getUsername());
        claims.setRole(user.getRole());
        return claims;
    }

    private UserClaims buildUserClaims(String username, String role) {
        UserDetails user = userRepository.findByUsername(username);
        if (user == null) {
            throw new UsernameNotFoundException("User not found: " + username);
        }
        UserClaims claims = buildUserClaims(user);
        claims.setRole(role);
        return claims;
    }

}
