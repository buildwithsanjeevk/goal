package com.example.registrationmail.registration;

import java.util.UUID;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/registrations")
public class RegistrationController {

	private final RegistrationPublisher registrationPublisher;

	public RegistrationController(RegistrationPublisher registrationPublisher) {
		this.registrationPublisher = registrationPublisher;
	}

	@PostMapping
	public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody RegistrationRequest request) {
		UUID registrationId = registrationPublisher.register(request);
		return ResponseEntity.accepted().body(new RegistrationResponse(
				registrationId,
				"ACCEPTED",
				"Registration accepted; welcome email processing is asynchronous."));
	}

	@PostMapping("/headers")
	public ResponseEntity<RegistrationResponse> registerWithHeaderExchange(
			@Valid @RequestBody RegistrationRequest request) {
		UUID registrationId = registrationPublisher.registerWithHeaders(request);
		return ResponseEntity.accepted().body(new RegistrationResponse(
				registrationId,
				"ACCEPTED",
				"Registration event accepted using the header exchange."));
	}

	@PostMapping("/fanout")
	public ResponseEntity<RegistrationResponse> registerWithFanoutExchange(
			@Valid @RequestBody FanoutRegistrationRequest request) {
		UUID registrationId = registrationPublisher.registerWithFanout(request);
		return ResponseEntity.accepted().body(new RegistrationResponse(
				registrationId,
				"ACCEPTED",
				"Registration event accepted using the fanout exchange."));
	}

	@PostMapping("/direct")
	public ResponseEntity<RegistrationResponse> registerWithDirectExchange(
			@Valid @RequestBody DirectRegistrationRequest request) {
		UUID registrationId = registrationPublisher.registerWithDirectExchange(request);
		return ResponseEntity.accepted().body(new RegistrationResponse(
				registrationId,
				"ACCEPTED",
				"Registration event accepted using the direct exchange."));
	}
}
