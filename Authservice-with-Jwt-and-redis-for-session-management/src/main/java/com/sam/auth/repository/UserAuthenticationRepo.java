package com.sam.auth.repository;

import com.sam.auth.domain.models.UserDetails;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;


public interface UserAuthenticationRepo extends JpaRepository<UserDetails, UUID> {
    boolean existsByUsername(String normalizedUsername);

    boolean existsByEmail(String normalizedEmail);

    UserDetails findByUsername(String lowerCase);
    UserDetails findByEmail(String email);

    UserDetails findByUsernameAndEmail(String username, String email);
}
