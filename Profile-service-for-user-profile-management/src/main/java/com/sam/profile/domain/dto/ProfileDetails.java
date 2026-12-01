package com.sam.profile.domain.dto;

import com.sam.profile.utility.ProfileVisibility;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;


@Entity
@Table(name = "user_profiles",
        uniqueConstraints = @UniqueConstraint(name = "uk_user_profiles_user_id", columnNames = "user_id"),
        indexes = {
                @Index(name = "idx_user_profiles_username", columnList = "username"),
                @Index(name = "idx_user_profiles_email", columnList = "email"),
                @Index(name = "idx_user_profiles_visibility", columnList = "visibility")
        })
@Getter
@Setter
@NoArgsConstructor
public class ProfileDetails {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(nullable = false, updatable = false)
    private UUID id;

    // Auth Service owns this identity; no cross-service foreign key.
    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(nullable = false, length = 100)
    private String username;

    // Contact details are returned only by authenticated self/admin endpoints.
    @Column(nullable = false, length = 255)
    private String email;

    @Column(name = "phone_no", length = 30)
    private String phoneNo;

    @Column(length = 500)
    private String address;

    @Column(length = 500)
    private String bio;

    @Column(name = "website_url", length = 500)
    private String websiteUrl;

    @Column(length = 150)
    private String location;

    @Column(name = "avatar_url", length = 1000)
    private String avatarUrl;

    @Column(name = "cover_image_url", length = 1000)
    private String coverImageUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false, length = 20)
    private ProfileVisibility visibility = ProfileVisibility.PUBLIC;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    private Long version;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
        if (visibility == null) visibility = ProfileVisibility.PUBLIC;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
