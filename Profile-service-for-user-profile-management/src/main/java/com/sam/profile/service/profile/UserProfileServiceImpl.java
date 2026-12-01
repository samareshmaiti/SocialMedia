package com.sam.profile.service.profile;

import com.sam.profile.domain.dto.ProfileDetails;

import com.sam.profile.domain.model.*;

import com.sam.profile.exception.ProfileNotFoundException;

import com.sam.profile.repository.UserProfileRepository;
import com.sam.profile.utility.ProfileVisibility;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserProfileServiceImpl implements UserProfileService {
    private final UserProfileRepository repository;

    @Override
    @Transactional
    public ProfileDetails createFromRegistration(UUID userId, String fullName, String username,
                                                 String email, String phoneNo, String address) {
        if (repository.existsByUserId(userId)) {
            throw new IllegalStateException("Profile already exists for user");
        }
        ProfileDetails profile = new ProfileDetails();
        profile.setUserId(userId);
        profile.setFullName(fullName.trim());
        profile.setUsername(username.trim());
        profile.setEmail(email.trim().toLowerCase(Locale.ROOT));
        profile.setPhoneNo(phoneNo);
        profile.setAddress(address);
        profile.setVisibility(ProfileVisibility.PUBLIC);
        return repository.save(profile);
    }

    @Override
    @Transactional(readOnly = true)
    public ProfileResponse getMyProfile(String username) {
        return ProfileResponse.from(findByUsername(username));
    }

    @Override
    @Transactional
    public ProfileResponse updateMyProfile(String authenticatedUsername, UpdateProfileRequest request) {
        ProfileDetails p = findByUsername(authenticatedUsername);
        if (request.getFullName() != null) p.setFullName(trimToNull(request.getFullName()));
        if (request.getBio() != null) p.setBio(trimToNull(request.getBio()));
        if (request.getWebsiteUrl() != null) p.setWebsiteUrl(trimToNull(request.getWebsiteUrl()));
        if (request.getLocation() != null) p.setLocation(trimToNull(request.getLocation()));
        if (request.getPhoneNo() != null) p.setPhoneNo(trimToNull(request.getPhoneNo()));
        if (request.getAddress() != null) p.setAddress(trimToNull(request.getAddress()));
        return ProfileResponse.from(repository.save(p));
    }

    @Override
    @Transactional
    public ProfileResponse updateMyAvatar(String username, ProfileImageRequest request) {
        ProfileDetails p = findByUsername(username);
        p.setAvatarUrl(request.imageUrl().trim());
        return ProfileResponse.from(repository.save(p));
    }

    @Override
    @Transactional
    public ProfileResponse updateMyCover(String username, ProfileImageRequest request) {
        ProfileDetails p = findByUsername(username);
        p.setCoverImageUrl(request.imageUrl().trim());
        return ProfileResponse.from(repository.save(p));
    }

    @Override
    @Transactional
    public void deleteMyAvatar(String username) {
        ProfileDetails p = findByUsername(username);
        p.setAvatarUrl(null);
        repository.save(p);
    }

    @Override
    @Transactional
    public void deleteMyCover(String username) {
        ProfileDetails p = findByUsername(username);
        p.setCoverImageUrl(null);
        repository.save(p);
    }

    @Override
    @Transactional
    public ProfileResponse updateMyPrivacy(String username, ProfilePrivacyRequest request) {
        ProfileDetails p = findByUsername(username);
        p.setVisibility(request.visibility());
        return ProfileResponse.from(repository.save(p));
    }

    @Override
    @Transactional(readOnly = true)
    public PublicProfileResponse getPublicProfile(String username) {
        ProfileDetails p = findByUsername(username);
        if (p.getVisibility() != ProfileVisibility.PUBLIC) {
            // Return 404 rather than disclosing that a private profile exists.
            throw new ProfileNotFoundException("Profile not found");
        }
        return PublicProfileResponse.from(p);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<PublicProfileResponse> searchPublicProfiles(String query, Pageable pageable) {
        String q = requireSearchQuery(query);
        return repository.searchVisible(q, ProfileVisibility.PUBLIC, pageable)
                .map(PublicProfileResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProfileResponse> adminSearchProfiles(String query, Pageable pageable) {
        String q = requireSearchQuery(query);
        return repository.searchAll(q, pageable).map(ProfileResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public ProfileResponse getByUserId(UUID userId) {
        return repository.findByUserId(userId).map(ProfileResponse::from)
                .orElseThrow(() -> new ProfileNotFoundException("Profile not found"));
    }

    private ProfileDetails findByUsername(String username) {
        return repository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ProfileNotFoundException("Profile not found"));
    }

    private static String requireSearchQuery(String query) {
        if (query == null || query.isBlank() || query.trim().length() < 2) {
            throw new IllegalArgumentException("Search query must contain at least 2 characters");
        }
        return query.trim();
    }

    private static String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
