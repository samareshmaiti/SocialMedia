package com.sam.auth.domain.models;


import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
@Table(name = "user_details")
public class UserDetails {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;
    @Column(name = "fullName",nullable = false)
    private String fullName;
    @Column(name = "username",nullable = false,unique = false)
    private String username;
    @ToString.Exclude
    @Column(name = "password", nullable = false, length = 100)
    private String password;
    @Column(name = "role",nullable = false)
    private String role;
    @Column(name = "email",nullable = false,unique = true)
    private String email;
    @Column(name = "phoneNo",nullable = false,unique = false)
    private String phoneNo;
    @Column(name = "address",nullable = false,unique = false)
    private String address;
    @Column(name = "createdAt",nullable = false,updatable = false)
    private LocalDateTime createdAt;
    @Column(name = "status",nullable = false)
    private String isActive;
    @Column(name = "profile_status", nullable = false, length = 30)
    private String profileStatus = "PENDING";
}
