package com.example.registrationmail.registration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

class DirectRegistrationRequestValidationTests {

	@Test
	void phoneNumberIsRequiredAndMustBeE164ForSmsChannel() {
		try (var factory = Validation.buildDefaultValidatorFactory()) {
			var validator = factory.getValidator();
			var smsWithoutPhone = new DirectRegistrationRequest(
					"Asha Sharma",
					"asha@example.com",
					DirectRegistrationChannel.SMS,
					null);
			var smsWithInvalidPhone = new DirectRegistrationRequest(
					"Asha Sharma",
					"asha@example.com",
					DirectRegistrationChannel.SMS,
					"415-555-2671");
			var smsWithValidPhone = new DirectRegistrationRequest(
					"Asha Sharma",
					"asha@example.com",
					DirectRegistrationChannel.SMS,
					"+14155552671");
			var emailWithoutPhone = new DirectRegistrationRequest(
					"Asha Sharma",
					"asha@example.com",
					DirectRegistrationChannel.EMAIL,
					null);

			assertFalse(validator.validate(smsWithoutPhone).isEmpty());
			assertFalse(validator.validate(smsWithInvalidPhone).isEmpty());
			assertTrue(validator.validate(smsWithValidPhone).isEmpty());
			assertTrue(validator.validate(emailWithoutPhone).isEmpty());
		}
	}
}
