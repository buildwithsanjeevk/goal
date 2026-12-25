package com.example.registrationmail.messaging;

import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class RabbitTopology {

	public static final String USER_EVENTS_EXCHANGE = "user.events";
	public static final String REGISTRATION_EMAIL_ROUTING_KEY = "user.registered";

	@Bean
	TopicExchange userEventsExchange() {
		return new TopicExchange(USER_EVENTS_EXCHANGE, true, false);
	}
}
