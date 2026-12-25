package com.example.registrationmail.mail;

import com.example.registrationmail.messaging.RabbitTopology;
import com.example.registrationmail.messaging.UserRegisteredEvent;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
public class WelcomeEmailListener {

	private final JavaMailSender mailSender;
	private final String fromAddress;

	public WelcomeEmailListener(
			JavaMailSender mailSender,
			@Value("${app.mail.from}") String fromAddress) {
		this.mailSender = mailSender;
		this.fromAddress = fromAddress;
	}

	@RabbitListener(queues = RabbitTopology.REGISTRATION_EMAIL_QUEUE)
	public void sendWelcomeEmail(UserRegisteredEvent event) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(fromAddress);
		message.setTo(event.email());
		message.setSubject("Welcome aboard!");
		message.setText("""
				Hi %s,

				Your account registration was received successfully.
				Registration reference: %s

				Thanks,
				The Example App team
				""".formatted(event.name(), event.eventId()));

		mailSender.send(message);
	}
}
