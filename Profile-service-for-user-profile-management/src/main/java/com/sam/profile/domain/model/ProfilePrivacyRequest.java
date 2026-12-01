package com.sam.profile.domain.model;


import com.sam.profile.utility.ProfileVisibility;
import jakarta.validation.constraints.NotNull;

public record ProfilePrivacyRequest(@NotNull ProfileVisibility visibility) { }
