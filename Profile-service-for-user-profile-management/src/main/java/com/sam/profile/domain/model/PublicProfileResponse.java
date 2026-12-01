package com.sam.profile.domain.model;

import com.sam.profile.domain.dto.ProfileDetails;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/** Public-safe representation: never exposes email, phone number or street address. */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PublicProfileResponse{
    private UUID userId;
    private String username;
    private String fullName;
    private String bio;
    private String websiteUrl;
    private String location;
    private String avatarUrl;
    private String coverImageUrl;
    private LocalDateTime createdAt;

    public static PublicProfileResponse from(ProfileDetails p) {
        return new PublicProfileResponse(
                p.getUserId(),
                p.getUsername(),
                p.getFullName(),
                p.getBio(),
                p.getWebsiteUrl(),
                p.getLocation(),
                p.getAvatarUrl(),
                p.getCoverImageUrl(),
                p.getCreatedAt()
        );
    }
}

