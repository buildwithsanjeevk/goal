package com.example.registrationmail.registration;

import java.time.Instant;
import java.util.UUID;

import com.example.registrationmail.messaging.RabbitTopology;
import com.example.registrationmail.messaging.UserRegisteredEvent;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class RegistrationPublisher {

	private final RabbitTemplate rabbitTemplate;

	public RegistrationPublisher(RabbitTemplate rabbitTemplate) {
		this.rabbitTemplate = rabbitTemplate;
	}

	public UUID register(RegistrationRequest request) {
		UUID registrationId = UUID.randomUUID();
		UserRegisteredEvent event = new UserRegisteredEvent(
				registrationId,
				request.name().trim(),
				request.email().trim(),
				Instant.now());

		rabbitTemplate.convertAndSend(
				RabbitTopology.USER_EVENTS_EXCHANGE,
				RabbitTopology.REGISTRATION_EMAIL_ROUTING_KEY,
				event,
				message -> {
					message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
					message.getMessageProperties().setMessageId(registrationId.toString());
					return message;
				});

		return registrationId;
	}
}
