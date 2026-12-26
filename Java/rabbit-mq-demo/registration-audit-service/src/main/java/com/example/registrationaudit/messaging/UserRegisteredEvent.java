package com.example.registrationaudit.messaging;

import java.time.Instant;
import java.util.UUID;

public record UserRegisteredEvent(UUID eventId, String name, String email, Instant registeredAt) {

	public static final String TYPE_ID = "user.registered.v1";
}
