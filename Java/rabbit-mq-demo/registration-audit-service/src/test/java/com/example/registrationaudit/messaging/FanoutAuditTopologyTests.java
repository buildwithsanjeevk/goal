package com.example.registrationaudit.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FanoutAuditTopologyTests {

	@Test
	void auditQueueIsBoundToFanoutExchange() {
		FanoutAuditTopology topology = new FanoutAuditTopology();
		var exchange = topology.userRegistrationFanoutExchange();
		var queue = topology.registrationFanoutAuditQueue();
		var binding = topology.registrationFanoutAuditBinding(queue, exchange);

		assertEquals(FanoutAuditTopology.USER_REGISTRATION_FANOUT_EXCHANGE, binding.getExchange());
		assertEquals(FanoutAuditTopology.REGISTRATION_FANOUT_AUDIT_QUEUE, binding.getDestination());
		assertEquals(FanoutAuditTopology.DEAD_LETTER_EXCHANGE,
				queue.getArguments().get("x-dead-letter-exchange"));
	}
}
