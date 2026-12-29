package com.example.smsconsumer.messaging;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class RegistrationSmsListenerTests {

	private final SmsDeliveryService deliveryService = new SmsDeliveryService();
	private final RegistrationSmsListener listener = new RegistrationSmsListener(deliveryService);

	@Test
	void oddRegisteredAtSecondFails() {
		var event = eventAtSecond(1);

		assertThrows(IllegalStateException.class, () -> listener.sendRegistrationSms(event));
	}

	@Test
	void evenRegisteredAtSecondCompletes() {
		var event = eventAtSecond(2);

		assertDoesNotThrow(() -> listener.sendRegistrationSms(event));
	}

	@Test
	void oddRegisteredAtSecondSucceedsWhenReplayedFromDeadLetterQueue() {
		var event = eventAtSecond(1);

		assertDoesNotThrow(() -> deliveryService.replayFromDeadLetterQueue(event));
	}

	private UserRegisteredEvent eventAtSecond(long second) {
		return new UserRegisteredEvent(
				UUID.randomUUID(),
				"Test User",
				"test@example.com",
				Instant.ofEpochSecond(second),
				"+14155552671");
	}
}
