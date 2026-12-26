package com.example.smsconsumer.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class RegistrationSmsListener {

	private static final Logger log = LoggerFactory.getLogger(RegistrationSmsListener.class);

	@RabbitListener(queues = SmsRabbitTopology.REGISTRATION_SMS_QUEUE)
	public void sendRegistrationSms(UserRegisteredEvent event) {
		if (event.phoneNumber() == null || event.phoneNumber().isBlank()) {
			throw new IllegalArgumentException("Registration SMS event must include a phone number");
		}

		log.info("Simulated registration SMS delivery completed: eventId={}", event.eventId());
	}
}
