package com.example.registrationmail.registration;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record RegistrationRequest(
		@NotBlank(message = "Name is required") String name,
		@NotBlank(message = "Email is required")
		@Email(message = "Email must be valid") String email) {
}
