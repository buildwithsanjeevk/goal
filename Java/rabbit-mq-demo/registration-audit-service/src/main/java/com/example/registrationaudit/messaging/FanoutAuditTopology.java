package com.example.registrationaudit.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.FanoutExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class FanoutAuditTopology {

	public static final String USER_REGISTRATION_FANOUT_EXCHANGE = "user.registration.fanout";
	public static final String REGISTRATION_FANOUT_AUDIT_QUEUE = "user.registration.fanout.audit";
	public static final String DEAD_LETTER_EXCHANGE = "user.registration.fanout.audit.dlx";
	public static final String REGISTRATION_FANOUT_AUDIT_DLQ = "user.registration.fanout.audit.dlq";
	public static final String DEAD_LETTER_ROUTING_KEY = "user.registration.fanout.audit.dead";

	@Bean
	FanoutExchange userRegistrationFanoutExchange() {
		return new FanoutExchange(USER_REGISTRATION_FANOUT_EXCHANGE, true, false);
	}

	@Bean
	Queue registrationFanoutAuditQueue() {
		return QueueBuilder.durable(REGISTRATION_FANOUT_AUDIT_QUEUE)
				.deadLetterExchange(DEAD_LETTER_EXCHANGE)
				.deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
				.build();
	}

	@Bean
	Binding registrationFanoutAuditBinding(
			Queue registrationFanoutAuditQueue,
			FanoutExchange userRegistrationFanoutExchange) {
		return BindingBuilder.bind(registrationFanoutAuditQueue).to(userRegistrationFanoutExchange);
	}

	@Bean
	DirectExchange fanoutAuditDeadLetterExchange() {
		return new DirectExchange(DEAD_LETTER_EXCHANGE, true, false);
	}

	@Bean
	Queue registrationFanoutAuditDeadLetterQueue() {
		return QueueBuilder.durable(REGISTRATION_FANOUT_AUDIT_DLQ).build();
	}

	@Bean
	Binding registrationFanoutAuditDeadLetterBinding(
			Queue registrationFanoutAuditDeadLetterQueue,
			@Qualifier("fanoutAuditDeadLetterExchange") DirectExchange deadLetterExchange) {
		return BindingBuilder.bind(registrationFanoutAuditDeadLetterQueue)
				.to(deadLetterExchange)
				.with(DEAD_LETTER_ROUTING_KEY);
	}
}
