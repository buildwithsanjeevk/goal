package com.example.registrationaudit.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class FanoutRegistrationAuditListener {

	private static final Logger log = LoggerFactory.getLogger(FanoutRegistrationAuditListener.class);

	@RabbitListener(queues = FanoutAuditTopology.REGISTRATION_FANOUT_AUDIT_QUEUE)
	public void auditRegistration(UserRegisteredEvent event) {
		log.info("Fanout registration audit received: eventId={}", event.eventId());
	}
}
