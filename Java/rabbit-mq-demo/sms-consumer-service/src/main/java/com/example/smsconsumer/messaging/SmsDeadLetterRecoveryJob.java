package com.example.smsconsumer.messaging;

import java.io.IOException;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.GetResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class SmsDeadLetterRecoveryJob {

	private static final Logger log = LoggerFactory.getLogger(SmsDeadLetterRecoveryJob.class);
	private static final int MAX_MESSAGES_PER_RUN = 10;

	private final RabbitTemplate rabbitTemplate;
	private final ObjectMapper objectMapper;
	private final SmsDeliveryService smsDeliveryService;

	public SmsDeadLetterRecoveryJob(
			RabbitTemplate rabbitTemplate,
			ObjectMapper objectMapper,
			SmsDeliveryService smsDeliveryService) {
		this.rabbitTemplate = rabbitTemplate;
		this.objectMapper = objectMapper;
		this.smsDeliveryService = smsDeliveryService;
	}

	@Scheduled(initialDelay = 30_000L, fixedDelay = 30_000L)
	public void recoverDeadLetterMessages() {
		for (int i = 0; i < MAX_MESSAGES_PER_RUN; i++) {
			RecoveryResult result = recoverOne();
			if (result != RecoveryResult.PROCESSED) {
				return;
			}
		}
	}

	private RecoveryResult recoverOne() {
		try {
			return rabbitTemplate.execute(channel -> processOne(channel));
		} catch (AmqpException exception) {
			log.error("Could not recover a message from the SMS DLQ", exception);
			return RecoveryResult.FAILED;
		}
	}

	private RecoveryResult processOne(Channel channel) throws IOException {
		GetResponse response = channel.basicGet(SmsRabbitTopology.REGISTRATION_SMS_DLQ, false);
		if (response == null) {
			return RecoveryResult.EMPTY;
		}

		long deliveryTag = response.getEnvelope().getDeliveryTag();
		String messageId = response.getProps().getMessageId();
		UserRegisteredEvent event;
		try {
			event = objectMapper.readValue(response.getBody(), UserRegisteredEvent.class);
			smsDeliveryService.replayFromDeadLetterQueue(event);
		} catch (Exception exception) {
			channel.basicNack(deliveryTag, false, true);
			log.error("SMS DLQ replay failed; message returned to the DLQ: messageId={}", messageId, exception);
			return RecoveryResult.FAILED;
		}

		channel.basicAck(deliveryTag, false);
		log.info("Removed successfully replayed message from SMS DLQ: eventId={}", event.eventId());
		return RecoveryResult.PROCESSED;
	}

	private enum RecoveryResult {
		EMPTY,
		PROCESSED,
		FAILED
	}
}
