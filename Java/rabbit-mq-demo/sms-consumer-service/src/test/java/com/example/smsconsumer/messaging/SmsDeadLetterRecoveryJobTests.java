package com.example.smsconsumer.messaging;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;

import com.rabbitmq.client.AMQP;
import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Envelope;
import com.rabbitmq.client.GetResponse;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.ChannelCallback;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import tools.jackson.databind.ObjectMapper;

class SmsDeadLetterRecoveryJobTests {

	private final RabbitTemplate rabbitTemplate = mock(RabbitTemplate.class);
	private final ObjectMapper objectMapper = mock(ObjectMapper.class);
	private final SmsDeliveryService smsDeliveryService = mock(SmsDeliveryService.class);
	private final Channel channel = mock(Channel.class);
	private final SmsDeadLetterRecoveryJob job =
			new SmsDeadLetterRecoveryJob(rabbitTemplate, objectMapper, smsDeliveryService);
	private final UserRegisteredEvent event = new UserRegisteredEvent(
			UUID.randomUUID(),
			"Test User",
			"test@example.com",
			Instant.ofEpochSecond(1),
			"+14155552671");

	@Test
	void successfulReplayAcknowledgesDlqMessage() throws Exception {
		stubSingleMessage();

		job.recoverDeadLetterMessages();

		verify(smsDeliveryService).replayFromDeadLetterQueue(event);
		verify(channel).basicAck(1L, false);
	}

	@Test
	void failedReplayReturnsMessageToDlq() throws Exception {
		stubSingleMessage();
		doThrow(new IllegalStateException("temporary failure"))
				.when(smsDeliveryService)
				.replayFromDeadLetterQueue(event);

		job.recoverDeadLetterMessages();

		verify(channel).basicNack(1L, false, true);
	}

	private void stubSingleMessage() throws Exception {
		var response = new GetResponse(
				new Envelope(1L, false, "", SmsRabbitTopology.REGISTRATION_SMS_DLQ),
				new AMQP.BasicProperties.Builder().messageId(event.eventId().toString()).build(),
				new byte[0],
				0);
		when(channel.basicGet(SmsRabbitTopology.REGISTRATION_SMS_DLQ, false))
				.thenReturn(response, null);
		when(objectMapper.readValue(any(byte[].class), eq(UserRegisteredEvent.class)))
				.thenReturn(event);
		when(rabbitTemplate.execute(any(ChannelCallback.class))).thenAnswer(invocation -> {
			ChannelCallback<?> callback = invocation.getArgument(0);
			return callback.doInRabbit(channel);
		});
	}
}
