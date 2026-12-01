package com.sam.profile;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ProfileServiceForUserProfileManagementApplication {

	public static void main(String[] args) {
		SpringApplication.run(ProfileServiceForUserProfileManagementApplication.class, args);
	}

}
