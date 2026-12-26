package com.example.registrationmail.messaging;

import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.HeadersExchange;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class RabbitTopology {

	public static final String USER_EVENTS_EXCHANGE = "user.events";
	public static final String REGISTRATION_EMAIL_ROUTING_KEY = "user.registered";
	public static final String USER_EVENTS_HEADERS_EXCHANGE = "user.events.headers";
	public static final String USER_REGISTRATION_FANOUT_EXCHANGE = "user.registration.fanout";
	public static final String USER_REGISTRATION_DIRECT_EXCHANGE = "user.registration.direct";
	public static final String REGISTRATION_DIRECT_EMAIL_ROUTING_KEY = "registration.email";
	public static final String REGISTRATION_DIRECT_SMS_ROUTING_KEY = "registration.sms";
	public static final String EVENT_TYPE_HEADER = "eventType";
	public static final String USER_REGISTERED_EVENT_TYPE = "user.registered";
	public static final String SCHEMA_VERSION_HEADER = "schemaVersion";
	public static final String USER_REGISTERED_SCHEMA_VERSION = "1";

	@Bean
	TopicExchange userEventsExchange() {
		return new TopicExchange(USER_EVENTS_EXCHANGE, true, false);
	}

	@Bean
	HeadersExchange userEventsHeadersExchange() {
		return new HeadersExchange(USER_EVENTS_HEADERS_EXCHANGE, true, false);
	}

	@Bean
	FanoutExchange userRegistrationFanoutExchange() {
		return new FanoutExchange(USER_REGISTRATION_FANOUT_EXCHANGE, true, false);
	}

	@Bean
	DirectExchange userRegistrationDirectExchange() {
		return new DirectExchange(USER_REGISTRATION_DIRECT_EXCHANGE, true, false);
	}
}
