package com.example.registrationaudit.messaging;

import java.util.Map;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.HeadersExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class HeaderExchangeTopology {

	public static final String USER_EVENTS_HEADERS_EXCHANGE = "user.events.headers";
	public static final String REGISTRATION_AUDIT_QUEUE = "user.registration.headers.audit";
	public static final String EVENT_TYPE_HEADER = "eventType";
	public static final String USER_REGISTERED_EVENT_TYPE = "user.registered";
	public static final String SCHEMA_VERSION_HEADER = "schemaVersion";
	public static final String USER_REGISTERED_SCHEMA_VERSION = "1";
	public static final String DEAD_LETTER_EXCHANGE = "user.events.headers.dlx";
	public static final String REGISTRATION_AUDIT_DLQ = "user.registration.headers.audit.dlq";
	public static final String DEAD_LETTER_ROUTING_KEY = "user.registered.audit.dead";

	@Bean
	HeadersExchange userEventsHeadersExchange() {
		return new HeadersExchange(USER_EVENTS_HEADERS_EXCHANGE, true, false);
	}

	@Bean
	Queue registrationAuditQueue() {
		return QueueBuilder.durable(REGISTRATION_AUDIT_QUEUE)
				.deadLetterExchange(DEAD_LETTER_EXCHANGE)
				.deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
				.build();
	}

	@Bean
	Binding registrationAuditBinding(Queue registrationAuditQueue, HeadersExchange userEventsHeadersExchange) {
		return BindingBuilder.bind(registrationAuditQueue)
				.to(userEventsHeadersExchange)
				.whereAll(Map.of(
						EVENT_TYPE_HEADER, USER_REGISTERED_EVENT_TYPE,
						SCHEMA_VERSION_HEADER, USER_REGISTERED_SCHEMA_VERSION))
				.match();
	}

	@Bean
	DirectExchange userEventsHeadersDeadLetterExchange() {
		return new DirectExchange(DEAD_LETTER_EXCHANGE, true, false);
	}

	@Bean
	Queue registrationAuditDeadLetterQueue() {
		return QueueBuilder.durable(REGISTRATION_AUDIT_DLQ).build();
	}

	@Bean
	Binding registrationAuditDeadLetterBinding(
			Queue registrationAuditDeadLetterQueue,
			DirectExchange userEventsHeadersDeadLetterExchange) {
		return BindingBuilder.bind(registrationAuditDeadLetterQueue)
				.to(userEventsHeadersDeadLetterExchange)
				.with(DEAD_LETTER_ROUTING_KEY);
	}
}
