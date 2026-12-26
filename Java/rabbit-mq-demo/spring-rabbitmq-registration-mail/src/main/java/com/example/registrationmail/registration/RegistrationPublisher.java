package com.example.registrationmail.registration;

import java.time.Instant;
import java.util.UUID;

import com.example.registrationmail.messaging.RabbitTopology;
import com.example.registrationmail.messaging.UserRegisteredEvent;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

@Service
public class RegistrationPublisher {

	private final RabbitTemplate rabbitTemplate;

	public RegistrationPublisher(RabbitTemplate rabbitTemplate) {
		this.rabbitTemplate = rabbitTemplate;
	}

	public UUID register(RegistrationRequest request) {
		UserRegisteredEvent event = createEvent(request);
		rabbitTemplate.convertAndSend(
				RabbitTopology.USER_EVENTS_EXCHANGE,
				RabbitTopology.REGISTRATION_EMAIL_ROUTING_KEY,
				event,
				persistentMessage(event.eventId()));

		return event.eventId();
	}

	public UUID registerWithHeaders(RegistrationRequest request) {
		UserRegisteredEvent event = createEvent(request);
		rabbitTemplate.convertAndSend(
				RabbitTopology.USER_EVENTS_HEADERS_EXCHANGE,
				"",
				event,
				message -> {
					persistentMessage(event.eventId()).postProcessMessage(message);
					message.getMessageProperties().setHeader(
							RabbitTopology.EVENT_TYPE_HEADER,
							RabbitTopology.USER_REGISTERED_EVENT_TYPE);
					message.getMessageProperties().setHeader(
							RabbitTopology.SCHEMA_VERSION_HEADER,
							RabbitTopology.USER_REGISTERED_SCHEMA_VERSION);
					return message;
				});

		return event.eventId();
	}

	private UserRegisteredEvent createEvent(RegistrationRequest request) {
		return new UserRegisteredEvent(
				UUID.randomUUID(),
				request.name().trim(),
				request.email().trim(),
				Instant.now());
	}

	private MessagePostProcessor persistentMessage(UUID eventId) {
		return message -> {
			message.getMessageProperties().setDeliveryMode(MessageDeliveryMode.PERSISTENT);
			message.getMessageProperties().setMessageId(eventId.toString());
			return message;
		};
	}
}
