
package com.sam.profile.controller;


import com.sam.profile.domain.model.*;
import com.sam.profile.service.profile.UserProfileService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/profiles")
@RequiredArgsConstructor
@Validated
@Tag(name = "User Profile", description = "APIs for managing user profiles, profile images, privacy and public profile discovery")
public class UserProfileController {

    private final UserProfileService profileService;
    
    // MY PROFILE
    @GetMapping("/me")
    @Operation(summary = "Get my profile", description = "Retrieves the authenticated user's complete private profile.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile retrieved successfully", content = @Content(schema = @Schema(implementation = ProfileResponse.class))),
            @ApiResponse(responseCode = "401", description = "User is not authenticated", content = @Content),
            @ApiResponse(responseCode = "404", description = "Profile not found", content = @Content)
    })
    public ResponseEntity<ProfileResponse> getMyProfile(Authentication authentication) {

        return ResponseEntity.ok(    profileService.getMyProfile(authentication.getName())
        );
    }

    @PatchMapping("/me")
    @Operation(summary = "Update my profile", description = "Updates the authenticated user's editable profile information.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Profile updated successfully", content = @Content(schema = @Schema(implementation = ProfileResponse.class))),
            @ApiResponse(responseCode = "400", description = "Invalid profile information", content = @Content),@ApiResponse(responseCode = "401",description = "User is not authenticated",content = @Content),
            @ApiResponse(responseCode = "404",description = "Profile not found",content = @Content)
    })
    public ResponseEntity<ProfileResponse> updateMyProfile(Authentication authentication,@Valid @RequestBody UpdateProfileRequest request) {

        return ResponseEntity.ok(
                profileService.updateMyProfile(
                        authentication.getName(),
                        request
                )
        );
    }

    // --------------------------------------------------
    // PROFILE AVATAR
    // --------------------------------------------------

    @PatchMapping("/me/avatar")
    @Operation(summary = "Update my profile avatar",description = "Updates the authenticated user's profile avatar using the supplied image information."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200",description = "Avatar updated successfully",content = @Content(schema = @Schema(implementation = ProfileResponse.class))),
            @ApiResponse(responseCode = "400",description = "Invalid image information",content = @Content),
            @ApiResponse(responseCode = "401",description = "User is not authenticated",content = @Content),
            @ApiResponse(responseCode = "404",description = "Profile not found",content = @Content)
    })
    public ResponseEntity<ProfileResponse> updateAvatar(Authentication authentication,@Valid @RequestBody ProfileImageRequest request) {

        return ResponseEntity.ok(
                profileService.updateMyAvatar(
                        authentication.getName(),
                        request
                )
        );
    }

    @DeleteMapping("/me/avatar")
    @Operation(summary = "Delete my profile avatar",description = "Removes the authenticated user's profile avatar."
    )
    @ApiResponses({@ApiResponse(responseCode = "204",description = "Avatar deleted successfully"),@ApiResponse(responseCode = "401",description = "User is not authenticated",content = @Content),@ApiResponse(responseCode = "404",description = "Profile not found",content = @Content)
    })
    public ResponseEntity<Void> deleteAvatar(Authentication authentication) {

        profileService.deleteMyAvatar(authentication.getName());

        return ResponseEntity.noContent().build();
    }

    // --------------------------------------------------
    // PROFILE COVER IMAGE
    // --------------------------------------------------

    @PatchMapping("/me/cover")
    @Operation(summary = "Update my profile cover image",description = "Updates the authenticated user's profile cover image."
    )
    @ApiResponses({@ApiResponse(responseCode = "200",description = "Cover image updated successfully",content = @Content(schema = @Schema(implementation = ProfileResponse.class))),@ApiResponse(responseCode = "400",description = "Invalid image information",content = @Content),@ApiResponse(responseCode = "401",description = "User is not authenticated",content = @Content),@ApiResponse(responseCode = "404",description = "Profile not found",content = @Content)
    })
    public ResponseEntity<ProfileResponse> updateCover(Authentication authentication,@Valid @RequestBody ProfileImageRequest request) {

        return ResponseEntity.ok(    profileService.updateMyCover(    authentication.getName(), request    )
        );
    }

    @DeleteMapping("/me/cover")
    @Operation(summary = "Delete my profile cover image",description = "Removes the authenticated user's profile cover image."
    )
    @ApiResponses({@ApiResponse(responseCode = "204",description = "Cover image deleted successfully"),@ApiResponse(responseCode = "401",description = "User is not authenticated",content = @Content),@ApiResponse(responseCode = "404",description = "Profile not found",content = @Content)
    })
    public ResponseEntity<Void> deleteCover(Authentication authentication) {

        profileService.deleteMyCover(authentication.getName());

        return ResponseEntity.noContent().build();
    }

    // --------------------------------------------------
    // PROFILE PRIVACY
    // --------------------------------------------------

    @PatchMapping("/me/privacy")
    @Operation(summary = "Update my profile privacy",description = "Changes the authenticated user's profile visibility settings."
    )
    @ApiResponses({@ApiResponse(responseCode = "200",description = "Privacy settings updated successfully",content = @Content(schema = @Schema(implementation = ProfileResponse.class))),@ApiResponse(responseCode = "400",description = "Invalid privacy settings",content = @Content),@ApiResponse(responseCode = "401",description = "User is not authenticated",content = @Content),@ApiResponse(responseCode = "404",description = "Profile not found",content = @Content)
    })
    public ResponseEntity<ProfileResponse> updatePrivacy(Authentication authentication,@Valid @RequestBody ProfilePrivacyRequest request) {

        return ResponseEntity.ok(    profileService.updateMyPrivacy(    authentication.getName(), request    )
        );
    }

    // --------------------------------------------------
    // PUBLIC PROFILES
    // --------------------------------------------------

    @GetMapping("/public/{username}")
    @Operation(summary = "Get public profile by username",description = "Retrieves the public-safe profile information of a user. Private contact information is never exposed."
    )
    @ApiResponses({@ApiResponse(responseCode = "200",description = "Public profile retrieved successfully",content = @Content(schema = @Schema(implementation = PublicProfileResponse.class))),@ApiResponse(responseCode = "404",description = "Public profile not found",content = @Content)
    })
    public ResponseEntity<PublicProfileResponse> getPublicProfile(@Parameter(description = "Username of the profile",required = true,example = "john_doe")@PathVariable String username) {

        return ResponseEntity.ok(    profileService.getPublicProfile(username)
        );
    }

    @GetMapping("/search")
    @Operation(summary = "Search public profiles",description = "Searches publicly discoverable profiles by username, full name or other supported profile fields."
    )
    @ApiResponses({@ApiResponse(responseCode = "200",description = "Profiles retrieved successfully"),@ApiResponse(responseCode = "400",description = "Invalid search or pagination parameters",content = @Content)
    })
    public ResponseEntity<Page<PublicProfileResponse>> searchPublicProfiles(@Parameter(description = "Search keyword",required = true,example = "john")@RequestParam@NotBlank@Size(max = 100)String q,
@Parameter(description = "Zero-based page number",example = "0")@RequestParam(defaultValue = "0")@Min(0)int page,
@Parameter(description = "Number of records per page (maximum 50)",example = "20")@RequestParam(defaultValue = "20")@Min(1)@Max(50)int size) {

        PageRequest pageable = PageRequest.of(page, size);

        return ResponseEntity.ok(    profileService.searchPublicProfiles(q, pageable)
        );
    }

    // --------------------------------------------------
    // ADMIN PROFILE MANAGEMENT
    // --------------------------------------------------

    @GetMapping("/admin/users/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get user profile by ID (Admin)",description = "Allows administrators to retrieve a user's complete profile information."
    )
    @ApiResponses({@ApiResponse(responseCode = "200",description = "Profile retrieved successfully",content = @Content(schema = @Schema(implementation = ProfileResponse.class))),@ApiResponse(responseCode = "401",description = "User is not authenticated",content = @Content),@ApiResponse(responseCode = "403",description = "Administrator access required",content = @Content),@ApiResponse(responseCode = "404",description = "Profile not found",content = @Content)
    })
    public ResponseEntity<ProfileResponse> getProfileByUserId(@Parameter(description = "User UUID",required = true)@PathVariable UUID userId) {

        return ResponseEntity.ok(    profileService.getByUserId(userId)
        );
    }

    @GetMapping("/admin/search")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Search user profiles (Admin)",description = "Allows administrators to search user profiles, including private profile records."
    )
    @ApiResponses({@ApiResponse(responseCode = "200",description = "Profiles retrieved successfully"),@ApiResponse(responseCode = "400",description = "Invalid search or pagination parameters",content = @Content),@ApiResponse(responseCode = "401",description = "User is not authenticated",content = @Content),@ApiResponse(responseCode = "403",description = "Administrator access required",content = @Content)
    })
    public ResponseEntity<Page<ProfileResponse>> adminSearchProfiles(@Parameter(description = "Search keyword",required = true,example = "john")@RequestParam@NotBlank@Size(max = 100)String q,
@Parameter(description = "Zero-based page number",example = "0")@RequestParam(defaultValue = "0")@Min(0)int page,
@Parameter(description = "Number of records per page (maximum 50)",example = "20")@RequestParam(defaultValue = "20")@Min(1)@Max(50)int size) {

        PageRequest pageable = PageRequest.of(page, size);

        return ResponseEntity.ok(    profileService.adminSearchProfiles(q, pageable)
        );
    }
}
