package com.example.smsconsumer.messaging;

import java.time.ZoneOffset;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class SmsDeliveryService {

	private static final Logger log = LoggerFactory.getLogger(SmsDeliveryService.class);

	public void deliver(UserRegisteredEvent event) {
		process(event, false);
	}

	public void replayFromDeadLetterQueue(UserRegisteredEvent event) {
		process(event, true);
	}

	private void process(UserRegisteredEvent event, boolean replay) {
		if (event.phoneNumber() == null || event.phoneNumber().isBlank()) {
			throw new IllegalArgumentException("Registration SMS event must include a phone number");
		}

		int registeredSecond = event.registeredAt().atZone(ZoneOffset.UTC).getSecond();
		if (!replay && registeredSecond % 2 != 0) {
			throw new IllegalStateException(
					"Simulated SMS failure for odd registeredAt second: eventId=%s, registeredAt=%s"
							.formatted(event.eventId(), event.registeredAt()));
		}

		if (!replay) {
			log.info("Simulated registration SMS delivery completed: eventId={}", event.eventId());
		}
	}
}
