package com.example.emailconsumer.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class EmailRabbitTopologyTests {

	@Test
	void emailQueueIsBoundToFanoutExchange() {
		EmailRabbitTopology topology = new EmailRabbitTopology();
		var exchange = topology.userRegistrationFanoutExchange();
		var queue = topology.registrationEmailQueue();
		var binding = topology.registrationEmailFanoutBinding(queue, exchange);

		assertEquals(EmailRabbitTopology.USER_REGISTRATION_FANOUT_EXCHANGE, binding.getExchange());
		assertEquals(EmailRabbitTopology.REGISTRATION_EMAIL_QUEUE, binding.getDestination());
	}

	@Test
	void emailQueueUsesExactDirectExchangeRoutingKey() {
		EmailRabbitTopology topology = new EmailRabbitTopology();
		var exchange = topology.userRegistrationDirectExchange();
		var queue = topology.registrationEmailQueue();
		var binding = topology.registrationEmailDirectBinding(queue, exchange);

		assertEquals(EmailRabbitTopology.USER_REGISTRATION_DIRECT_EXCHANGE, binding.getExchange());
		assertEquals(EmailRabbitTopology.REGISTRATION_EMAIL_QUEUE, binding.getDestination());
		assertEquals(EmailRabbitTopology.REGISTRATION_DIRECT_EMAIL_ROUTING_KEY, binding.getRoutingKey());
	}
}
