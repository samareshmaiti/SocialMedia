
package com.sam.profile.domain.model;

import com.sam.profile.domain.dto.ProfileDetails;
import com.sam.profile.utility.ProfileVisibility;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Private self/admin response.
 * Contact information is intentionally excluded from public DTOs.
 */
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class ProfileResponse {

    private UUID id;
    private UUID userId;
    private String fullName;
    private String username;
    private String email;
    private String phoneNo;
    private String address;
    private String bio;
    private String websiteUrl;
    private String location;
    private String avatarUrl;
    private String coverImageUrl;
    private ProfileVisibility visibility;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;


    public static ProfileResponse from(ProfileDetails p) {
        return new ProfileResponse(
                p.getId(),
                p.getUserId(),
                p.getFullName(),
                p.getUsername(),
                p.getEmail(),
                p.getPhoneNo(),
                p.getAddress(),
                p.getBio(),
                p.getWebsiteUrl(),
                p.getLocation(),
                p.getAvatarUrl(),
                p.getCoverImageUrl(),
                p.getVisibility(),
                p.getCreatedAt(),
                p.getUpdatedAt()
        );
    }


}
