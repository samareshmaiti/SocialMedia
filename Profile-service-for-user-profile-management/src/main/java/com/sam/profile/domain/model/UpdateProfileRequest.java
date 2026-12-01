
package com.sam.profile.domain.model;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class UpdateProfileRequest {

        @Size(min = 2, max = 150)
        @Pattern(regexp = "^$|.*\\S.*$", message = "Full name cannot contain only whitespace")
        private String fullName;

        @Size(max = 500)
        private String bio;

        @Pattern(regexp = "^$|^https?://.{1,490}$", message = "Website must be a valid HTTP or HTTPS URL")
        private String websiteUrl;

        @Size(max = 150)
        private String location;

        @Pattern(regexp = "^$|^[+0-9() .-]{7,30}$", message = "Invalid phone number")
        private String phoneNo;

        @Size(max = 500)
        private String address;


}
