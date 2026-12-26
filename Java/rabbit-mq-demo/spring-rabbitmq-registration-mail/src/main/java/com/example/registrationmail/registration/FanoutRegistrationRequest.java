package com.example.registrationmail.registration;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record FanoutRegistrationRequest(
		@NotBlank(message = "Name is required") String name,
		@NotBlank(message = "Email is required")
		@Email(message = "Email must be valid") String email,
		@NotBlank(message = "Phone number is required")
		@Pattern(regexp = "^\\+[1-9][0-9]{7,14}$", message = "Phone number must use E.164 format, e.g. +14155552671")
		String phoneNumber) {
}
