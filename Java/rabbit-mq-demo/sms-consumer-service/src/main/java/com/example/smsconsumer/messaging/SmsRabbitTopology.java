package com.example.smsconsumer.messaging;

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
public class SmsRabbitTopology {

	public static final String USER_REGISTRATION_FANOUT_EXCHANGE = "user.registration.fanout";
	public static final String USER_REGISTRATION_DIRECT_EXCHANGE = "user.registration.direct";
	public static final String REGISTRATION_SMS_QUEUE = "user.registration.sms";
	public static final String REGISTRATION_DIRECT_SMS_ROUTING_KEY = "registration.sms";
	public static final String DEAD_LETTER_EXCHANGE = "user.registration.sms.dlx";
	public static final String REGISTRATION_SMS_DLQ = "user.registration.sms.dlq";
	public static final String DEAD_LETTER_ROUTING_KEY = "user.registration.sms.dead";

	@Bean
	FanoutExchange userRegistrationFanoutExchange() {
		return new FanoutExchange(USER_REGISTRATION_FANOUT_EXCHANGE, true, false);
	}

	@Bean
	DirectExchange userRegistrationDirectExchange() {
		return new DirectExchange(USER_REGISTRATION_DIRECT_EXCHANGE, true, false);
	}

	@Bean
	Queue registrationSmsQueue() {
		return QueueBuilder.durable(REGISTRATION_SMS_QUEUE)
				.deadLetterExchange(DEAD_LETTER_EXCHANGE)
				.deadLetterRoutingKey(DEAD_LETTER_ROUTING_KEY)
				.build();
	}

	@Bean
	Binding registrationSmsBinding(
			Queue registrationSmsQueue,
			FanoutExchange userRegistrationFanoutExchange) {
		return BindingBuilder.bind(registrationSmsQueue).to(userRegistrationFanoutExchange);
	}

	@Bean
	Binding registrationSmsDirectBinding(
			Queue registrationSmsQueue,
			@Qualifier("userRegistrationDirectExchange") DirectExchange userRegistrationDirectExchange) {
		return BindingBuilder.bind(registrationSmsQueue)
				.to(userRegistrationDirectExchange)
				.with(REGISTRATION_DIRECT_SMS_ROUTING_KEY);
	}

	@Bean
	DirectExchange smsDeadLetterExchange() {
		return new DirectExchange(DEAD_LETTER_EXCHANGE, true, false);
	}

	@Bean
	Queue registrationSmsDeadLetterQueue() {
		return QueueBuilder.durable(REGISTRATION_SMS_DLQ).build();
	}

	@Bean
	Binding registrationSmsDeadLetterBinding(
			Queue registrationSmsDeadLetterQueue,
			@Qualifier("smsDeadLetterExchange") DirectExchange deadLetterExchange) {
		return BindingBuilder.bind(registrationSmsDeadLetterQueue)
				.to(deadLetterExchange)
				.with(DEAD_LETTER_ROUTING_KEY);
	}
}
