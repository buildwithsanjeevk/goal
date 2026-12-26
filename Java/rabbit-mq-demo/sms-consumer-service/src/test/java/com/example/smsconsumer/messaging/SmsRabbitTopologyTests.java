package com.example.smsconsumer.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class SmsRabbitTopologyTests {

	@Test
	void smsQueueIsBoundToFanoutExchangeAndHasDeadLetterExchange() {
		SmsRabbitTopology topology = new SmsRabbitTopology();
		var exchange = topology.userRegistrationFanoutExchange();
		var queue = topology.registrationSmsQueue();
		var binding = topology.registrationSmsBinding(queue, exchange);

		assertEquals(SmsRabbitTopology.USER_REGISTRATION_FANOUT_EXCHANGE, binding.getExchange());
		assertEquals(SmsRabbitTopology.REGISTRATION_SMS_QUEUE, binding.getDestination());
		assertEquals(
				SmsRabbitTopology.DEAD_LETTER_EXCHANGE,
				queue.getArguments().get("x-dead-letter-exchange"));
	}

	@Test
	void smsQueueUsesExactDirectExchangeRoutingKey() {
		SmsRabbitTopology topology = new SmsRabbitTopology();
		var exchange = topology.userRegistrationDirectExchange();
		var queue = topology.registrationSmsQueue();
		var binding = topology.registrationSmsDirectBinding(queue, exchange);

		assertEquals(SmsRabbitTopology.USER_REGISTRATION_DIRECT_EXCHANGE, binding.getExchange());
		assertEquals(SmsRabbitTopology.REGISTRATION_SMS_QUEUE, binding.getDestination());
		assertEquals(SmsRabbitTopology.REGISTRATION_DIRECT_SMS_ROUTING_KEY, binding.getRoutingKey());
	}
}
