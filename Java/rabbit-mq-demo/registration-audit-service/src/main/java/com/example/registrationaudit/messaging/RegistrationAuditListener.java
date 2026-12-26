package com.example.registrationaudit.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class RegistrationAuditListener {

	private static final Logger log = LoggerFactory.getLogger(RegistrationAuditListener.class);

	@RabbitListener(queues = HeaderExchangeTopology.REGISTRATION_AUDIT_QUEUE)
	public void auditRegistration(UserRegisteredEvent event) {
		log.info("Header-routed registration received: eventId={}", event.eventId());
	}
}
