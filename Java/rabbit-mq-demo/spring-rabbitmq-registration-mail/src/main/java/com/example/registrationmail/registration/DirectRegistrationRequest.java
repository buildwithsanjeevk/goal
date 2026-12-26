package com.example.registrationmail.registration;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record DirectRegistrationRequest(
		@NotBlank(message = "Name is required") String name,
		@NotBlank(message = "Email is required")
		@Email(message = "Email must be valid") String email,
		@NotNull(message = "Channel is required") DirectRegistrationChannel channel,
		@Pattern(regexp = "^\\+[1-9][0-9]{7,14}$", message = "Phone number must use E.164 format, e.g. +14155552671")
		String phoneNumber) {

	@AssertTrue(message = "Phone number is required when channel is SMS")
	public boolean isPhoneNumberPresentForSms() {
		return channel != DirectRegistrationChannel.SMS || (phoneNumber != null && !phoneNumber.isBlank());
	}
}
