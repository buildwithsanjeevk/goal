package com.example.emailconsumer.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class EmailRabbitTopology {

	public static final String USER_EVENTS_EXCHANGE = "user.events";
	public static final String USER_REGISTRATION_FANOUT_EXCHANGE = "user.registration.fanout";
	public static final String USER_REGISTRATION_DIRECT_EXCHANGE = "user.registration.direct";
	public static final String REGISTRATION_EMAIL_ROUTING_KEY = "user.registered";
	public static final String REGISTRATION_DIRECT_EMAIL_ROUTING_KEY = "registration.email";
	public static final String REGISTRATION_EMAIL_QUEUE = "user.registration.email";
	public static final String DEAD_LETTER_EXCHANGE = "user.events.dlx";
	public static final String REGISTRATION_EMAIL_DLQ = "user.registration.email.dlq";
	public static final String DEAD_LETTER_ROUTING_KEY = "user.registered.dead";

	@Bean
	TopicExchange userEventsExchange() {
		return new TopicExchange(USER_EVENTS_EXCHANGE, true, false);
	}

	@Bean
	FanoutExchange userRegistrationFanoutExchange() {
		return new FanoutExchange(USER_REGISTRATION_FANOUT_EXCHANGE, true, false);
	}

	@Bean
	DirectExchange userRegistrationDirectExchange() {
		return new DirectExchange(USER_REGISTRATION_DIRECT_EXCHANGE, true, false);
	}

	@Bean
	Queue registrationEmailQueue() {
		return QueueBuilder.durable(REGISTRATION_EMAIL_QUEUE)
				.deadLetterExchange(DEAD_LETTER_EXCHANGE)
				.deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
				.build();
	}

	@Bean
	Binding registrationEmailBinding(Queue registrationEmailQueue, TopicExchange userEventsExchange) {
		return BindingBuilder.bind(registrationEmailQueue)
				.to(userEventsExchange)
				.with(REGISTRATION_EMAIL_ROUTING_KEY);
	}

	@Bean
	Binding registrationEmailFanoutBinding(
			Queue registrationEmailQueue,
			FanoutExchange userRegistrationFanoutExchange) {
		return BindingBuilder.bind(registrationEmailQueue).to(userRegistrationFanoutExchange);
	}

	@Bean
	Binding registrationEmailDirectBinding(
			Queue registrationEmailQueue,
			@Qualifier("userRegistrationDirectExchange") DirectExchange userRegistrationDirectExchange) {
		return BindingBuilder.bind(registrationEmailQueue)
				.to(userRegistrationDirectExchange)
				.with(REGISTRATION_DIRECT_EMAIL_ROUTING_KEY);
	}

	@Bean
	DirectExchange userEventsDeadLetterExchange() {
		return new DirectExchange(DEAD_LETTER_EXCHANGE, true, false);
	}

	@Bean
	Queue registrationEmailDeadLetterQueue() {
		return QueueBuilder.durable(REGISTRATION_EMAIL_DLQ).build();
	}

	@Bean
	Binding registrationEmailDeadLetterBinding(
			Queue registrationEmailDeadLetterQueue,
			@Qualifier("userEventsDeadLetterExchange") DirectExchange userEventsDeadLetterExchange) {
		return BindingBuilder.bind(registrationEmailDeadLetterQueue)
				.to(userEventsDeadLetterExchange)
				.with(DEAD_LETTER_ROUTING_KEY);
	}
}
