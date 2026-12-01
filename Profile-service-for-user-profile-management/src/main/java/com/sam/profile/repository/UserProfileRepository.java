
package com.sam.profile.repository;

import com.sam.profile.domain.dto.ProfileDetails;
import com.sam.profile.utility.ProfileVisibility;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface UserProfileRepository
        extends JpaRepository<ProfileDetails, UUID> {

    Optional<ProfileDetails> findByUserId(UUID userId);

    Optional<ProfileDetails> findByUsernameIgnoreCase(String username);

    boolean existsByUserId(UUID userId);

    @Query("""
        SELECT p
        FROM ProfileDetails p
        WHERE p.visibility = :visibility
          AND (
              LOWER(p.username) LIKE LOWER(CONCAT('%', :query, '%'))
              OR LOWER(p.fullName) LIKE LOWER(CONCAT('%', :query, '%'))
          )
        ORDER BY p.username ASC
        """)
    Page<ProfileDetails> searchVisible(
            @Param("query") String query,
            @Param("visibility") ProfileVisibility visibility,
            Pageable pageable
    );

    @Query("""
        SELECT p
        FROM ProfileDetails p
        WHERE LOWER(p.username) LIKE LOWER(CONCAT('%', :query, '%'))
           OR LOWER(p.fullName) LIKE LOWER(CONCAT('%', :query, '%'))
        ORDER BY p.username ASC
        """)
    Page<ProfileDetails> searchAll(
            @Param("query") String query,
            Pageable pageable
    );
}
