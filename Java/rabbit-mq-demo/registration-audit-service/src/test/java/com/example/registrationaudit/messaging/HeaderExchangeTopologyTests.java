package com.example.registrationaudit.messaging;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class HeaderExchangeTopologyTests {

	@Test
	void auditBindingRequiresEventTypeAndSchemaVersion() {
		HeaderExchangeTopology topology = new HeaderExchangeTopology();
		var exchange = topology.userEventsHeadersExchange();
		var queue = topology.registrationAuditQueue();
		var binding = topology.registrationAuditBinding(queue, exchange);

		assertEquals("all", binding.getArguments().get("x-match"));
		assertEquals(
				HeaderExchangeTopology.USER_REGISTERED_EVENT_TYPE,
				binding.getArguments().get(HeaderExchangeTopology.EVENT_TYPE_HEADER));
		assertEquals(
				HeaderExchangeTopology.USER_REGISTERED_SCHEMA_VERSION,
				binding.getArguments().get(HeaderExchangeTopology.SCHEMA_VERSION_HEADER));
	}
}
