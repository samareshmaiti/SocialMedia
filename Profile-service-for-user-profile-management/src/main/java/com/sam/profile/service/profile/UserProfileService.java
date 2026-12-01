package com.sam.profile.service.profile;

import com.sam.profile.domain.dto.*;
import com.sam.profile.domain.model.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface UserProfileService {
    ProfileDetails createFromRegistration(UUID userId, String fullName, String username,
                                       String email, String phoneNo, String address);
    ProfileResponse getMyProfile(String username);
    ProfileResponse updateMyProfile(String authenticatedUsername, UpdateProfileRequest request);
    ProfileResponse updateMyAvatar(String authenticatedUsername, ProfileImageRequest request);
    ProfileResponse updateMyCover(String authenticatedUsername, ProfileImageRequest request);
    void deleteMyAvatar(String authenticatedUsername);
    void deleteMyCover(String authenticatedUsername);
    ProfileResponse updateMyPrivacy(String authenticatedUsername, ProfilePrivacyRequest request);
    PublicProfileResponse getPublicProfile(String username);
    Page<PublicProfileResponse> searchPublicProfiles(String query, Pageable pageable);
    Page<ProfileResponse> adminSearchProfiles(String query, Pageable pageable);
    ProfileResponse getByUserId(UUID userId);
}
