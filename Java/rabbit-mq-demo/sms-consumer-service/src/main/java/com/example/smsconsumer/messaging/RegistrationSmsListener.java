package com.example.smsconsumer.messaging;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class RegistrationSmsListener {

	private final SmsDeliveryService smsDeliveryService;

	public RegistrationSmsListener(SmsDeliveryService smsDeliveryService) {
		this.smsDeliveryService = smsDeliveryService;
	}

	@RabbitListener(queues = SmsRabbitTopology.REGISTRATION_SMS_QUEUE)
	public void sendRegistrationSms(UserRegisteredEvent event) {
		smsDeliveryService.deliver(event);
	}
}
