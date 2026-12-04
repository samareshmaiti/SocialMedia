package com.sam.auth.controller;

import com.sam.auth.domain.dto.LoginRequest;
import com.sam.auth.domain.dto.PasswordResetRequest;
import com.sam.auth.domain.dto.RegisterRequest;
import com.sam.auth.domain.models.LoginResponse;
import com.sam.auth.exception.UserAlreadyExistsException;
import com.sam.auth.service.AuthenticationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@CrossOrigin(value = "*")
@RequestMapping("/v1/api/auth")
public class AuthenticationController {
    private final AuthenticationService authenticationService;

    public AuthenticationController(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @Operation(summary = "Login user", description = "Login user with username and password")
    @ApiResponse(responseCode = "200", description = "User logged in successfully")
    @SecurityRequirements
    @PostMapping("/login")
    private ResponseEntity<LoginResponse> loginUser(@RequestBody LoginRequest loginRequest){
        log.info("Login request received for username: {}", loginRequest.getUsername());
       LoginResponse loginResponse=new LoginResponse();
        try{
           loginResponse= authenticationService.login(loginRequest.getUsername(), loginRequest.getPassword());

        }catch (Exception e){
            return ResponseEntity.badRequest().body(null);
        }
        return ResponseEntity.ok(loginResponse);
    }
//    @SecurityRequirements -> remove the endpoint from security
@PostMapping("/register")
@Operation(summary = "Register a new user", description = "Creates a new user account and returns access & refresh tokens.")
@ApiResponses({
        @ApiResponse(responseCode = "201", description = "User registered successfully"),
        @ApiResponse(responseCode = "400", description = "Invalid input or username/email already exists"),
        @ApiResponse(responseCode = "403", description = "Attempted self-registration with restricted role")
})
public ResponseEntity<LoginResponse> register(@Valid @RequestBody RegisterRequest request) throws UserAlreadyExistsException {
        log.info("Register request received for username: {}", request.getUsername());
        LoginResponse loginResponse=new LoginResponse();
        try{
           loginResponse= authenticationService.register(request);
        } catch (UserAlreadyExistsException e) {
            return ResponseEntity.badRequest().body(loginResponse);
        }

    return ResponseEntity.status(HttpStatus.CREATED).body(loginResponse);
}
    @PostMapping("/refresh")
    @Operation(summary = "Rotate access token", description = "Validates the refresh token, detects reuse, and issues a new token pair.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tokens refreshed successfully"),
            @ApiResponse(responseCode = "401", description = "Refresh token expired, revoked, or reused")
    })
    public ResponseEntity<LoginResponse> refresh(@Valid @RequestBody String refreshToken) {
        log.info("Received refresh token request to generate new access token");
        LoginResponse response = authenticationService.refreshAccessToken(refreshToken);
        return ResponseEntity.ok(response);
    }
    @PostMapping("/logout")
    @Operation(
            summary = "Logout user",
            description = "Revokes the current access token (from Authorization header) and refresh token.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Logged out and tokens revoked successfully"),
            @ApiResponse(responseCode = "400", description = "Missing or malformed token payload")
    })
    public ResponseEntity<String> logout(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader,
            @RequestBody(required = false) String refreshToken
    ) {
        log.info("Logging out user with access token: {} and refresh token: {}", authHeader, refreshToken);
        String accessToken = extractBearerToken(authHeader);


        authenticationService.logout(accessToken, refreshToken);
        return ResponseEntity.ok("Logged out and tokens revoked successfully");
    }
    private String extractBearerToken(String authHeader) {
        log.info("Helper method, Extracting bearer token from Authorization header: {}", authHeader);
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            return authHeader.substring(7).trim();
        }
        return null;
    }
    @PostMapping("/logout-all")
    @Operation(
            summary = "Logout from all devices",
            description = "Revokes all active sessions and refresh tokens for the currently authenticated user, and blacklists the current access token.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "All sessions revoked successfully"),
            @ApiResponse(responseCode = "401", description = "Unauthorized or invalid token")
    })
    public ResponseEntity<String> logoutAllDevices(
            Authentication authentication,
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authHeader
    ) {
        log.info("Logging out user from all devices: {}", authentication.getName());
        String username = authentication.getName();
        String accessToken = extractBearerToken(authHeader);

        authenticationService.logoutAllDevices(username, accessToken);
        return ResponseEntity.ok("Logout from all device successful");
    }
    @PostMapping("/invalidate")
    @PreAuthorize("hasRole('ADMIN')") // Restrict to admins or internal services
    @Operation(
            summary = "Invalidate a specific token",
            description = "Admin/internal endpoint to immediately revoke a specific access or refresh token by its raw JWT string.",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Token invalidated successfully"),
            @ApiResponse(responseCode = "400", description = "Malformed or missing token"),
            @ApiResponse(responseCode = "403", description = "Insufficient privileges")
    })
    public ResponseEntity<Void> invalidateToken(@Valid @RequestBody String token) {
        log.info("Admin request to invalidate token: {}", token);
        authenticationService.invalidateToken(token);
        return ResponseEntity.noContent().build();
    }
    @PostMapping("/password-reset")
    @Operation(
            summary = "Reset user password",
            description = "Allows users to reset their password by providing a valid email and new password."
    )
    @ApiResponses(
            {
                    @ApiResponse(responseCode = "200", description = "Password reset successfully"),
                    @ApiResponse(responseCode = "400", description = "Invalid input or email not found"),
                    @ApiResponse(responseCode = "500", description = "Internal server error during password reset")
            }
    )
    public ResponseEntity<?> resetPassword(@Valid @RequestBody PasswordResetRequest passwordResetRequest){
        log.info("Received password reset request for email: {}", passwordResetRequest.getEmail());
        try {
            authenticationService.resetPassword(passwordResetRequest);
            return ResponseEntity.ok().body("Password reset successfully.");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error resetting password: " + e.getMessage());
        }
    }
}
