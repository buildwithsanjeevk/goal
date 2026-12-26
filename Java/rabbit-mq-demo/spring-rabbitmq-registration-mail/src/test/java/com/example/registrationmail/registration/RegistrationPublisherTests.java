package com.example.registrationmail.registration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import com.example.registrationmail.messaging.RabbitTopology;
import com.example.registrationmail.messaging.UserRegisteredEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessagePostProcessor;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

class RegistrationPublisherTests {

	@Test
	void publishesNormalizedRegistrationAsPersistentMessage() {
		RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
		RegistrationPublisher publisher = new RegistrationPublisher(rabbitTemplate);

		var registrationId = publisher.register(new RegistrationRequest(" Asha Sharma ", " asha@example.com "));

		ArgumentCaptor<UserRegisteredEvent> eventCaptor = ArgumentCaptor.forClass(UserRegisteredEvent.class);
		ArgumentCaptor<MessagePostProcessor> postProcessorCaptor = ArgumentCaptor.forClass(MessagePostProcessor.class);
		verify(rabbitTemplate).convertAndSend(
				eq(RabbitTopology.USER_EVENTS_EXCHANGE),
				eq(RabbitTopology.REGISTRATION_EMAIL_ROUTING_KEY),
				eventCaptor.capture(),
				postProcessorCaptor.capture());

		UserRegisteredEvent event = eventCaptor.getValue();
		assertEquals(registrationId, event.eventId());
		assertEquals("Asha Sharma", event.name());
		assertEquals("asha@example.com", event.email());
		assertNotNull(event.registeredAt());

		Message message = postProcessorCaptor.getValue().postProcessMessage(
				new Message(new byte[0], new MessageProperties()));
		assertEquals(MessageDeliveryMode.PERSISTENT, message.getMessageProperties().getDeliveryMode());
		assertEquals(registrationId.toString(), message.getMessageProperties().getMessageId());
	}

	@Test
	void publishesHeaderRoutedRegistrationWithMatchingHeaders() {
		RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
		RegistrationPublisher publisher = new RegistrationPublisher(rabbitTemplate);

		var registrationId = publisher.registerWithHeaders(
				new RegistrationRequest(" Asha Sharma ", " asha@example.com "));

		ArgumentCaptor<UserRegisteredEvent> eventCaptor = ArgumentCaptor.forClass(UserRegisteredEvent.class);
		ArgumentCaptor<MessagePostProcessor> postProcessorCaptor = ArgumentCaptor.forClass(MessagePostProcessor.class);
		verify(rabbitTemplate).convertAndSend(
				eq(RabbitTopology.USER_EVENTS_HEADERS_EXCHANGE),
				eq(""),
				eventCaptor.capture(),
				postProcessorCaptor.capture());

		UserRegisteredEvent event = eventCaptor.getValue();
		assertEquals(registrationId, event.eventId());
		assertEquals("Asha Sharma", event.name());
		assertEquals("asha@example.com", event.email());

		Message message = postProcessorCaptor.getValue().postProcessMessage(
				new Message(new byte[0], new MessageProperties()));
		assertEquals(MessageDeliveryMode.PERSISTENT, message.getMessageProperties().getDeliveryMode());
		assertEquals(registrationId.toString(), message.getMessageProperties().getMessageId());
		assertEquals(
				RabbitTopology.USER_REGISTERED_EVENT_TYPE,
				message.getMessageProperties().getHeaders().get(RabbitTopology.EVENT_TYPE_HEADER));
		assertEquals(
				RabbitTopology.USER_REGISTERED_SCHEMA_VERSION,
				message.getMessageProperties().getHeaders().get(RabbitTopology.SCHEMA_VERSION_HEADER));
	}

	@Test
	void publishesFanoutRegistrationWithPhoneAsPersistentMessage() {
		RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
		RegistrationPublisher publisher = new RegistrationPublisher(rabbitTemplate);

		var registrationId = publisher.registerWithFanout(new FanoutRegistrationRequest(
				" Asha Sharma ",
				" asha@example.com ",
				" +14155552671 "));

		ArgumentCaptor<UserRegisteredEvent> eventCaptor = ArgumentCaptor.forClass(UserRegisteredEvent.class);
		ArgumentCaptor<MessagePostProcessor> postProcessorCaptor = ArgumentCaptor.forClass(MessagePostProcessor.class);
		verify(rabbitTemplate).convertAndSend(
				eq(RabbitTopology.USER_REGISTRATION_FANOUT_EXCHANGE),
				eq(""),
				eventCaptor.capture(),
				postProcessorCaptor.capture());

		UserRegisteredEvent event = eventCaptor.getValue();
		assertEquals(registrationId, event.eventId());
		assertEquals("Asha Sharma", event.name());
		assertEquals("asha@example.com", event.email());
		assertEquals("+14155552671", event.phoneNumber());

		Message message = postProcessorCaptor.getValue().postProcessMessage(
				new Message(new byte[0], new MessageProperties()));
		assertEquals(MessageDeliveryMode.PERSISTENT, message.getMessageProperties().getDeliveryMode());
		assertEquals(registrationId.toString(), message.getMessageProperties().getMessageId());
	}

	@Test
	void routesDirectEmailChannelToExactRoutingKey() {
		RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
		RegistrationPublisher publisher = new RegistrationPublisher(rabbitTemplate);

		publisher.registerWithDirectExchange(new DirectRegistrationRequest(
				"Asha Sharma",
				"asha@example.com",
				DirectRegistrationChannel.EMAIL,
				null));

		verify(rabbitTemplate).convertAndSend(
				eq(RabbitTopology.USER_REGISTRATION_DIRECT_EXCHANGE),
				eq(RabbitTopology.REGISTRATION_DIRECT_EMAIL_ROUTING_KEY),
				any(UserRegisteredEvent.class),
				any(MessagePostProcessor.class));
	}

	@Test
	void routesDirectSmsChannelToExactRoutingKey() {
		RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
		RegistrationPublisher publisher = new RegistrationPublisher(rabbitTemplate);

		publisher.registerWithDirectExchange(new DirectRegistrationRequest(
				"Asha Sharma",
				"asha@example.com",
				DirectRegistrationChannel.SMS,
				"+14155552671"));

		verify(rabbitTemplate).convertAndSend(
				eq(RabbitTopology.USER_REGISTRATION_DIRECT_EXCHANGE),
				eq(RabbitTopology.REGISTRATION_DIRECT_SMS_ROUTING_KEY),
				any(UserRegisteredEvent.class),
				any(MessagePostProcessor.class));
	}
}
