package com.example.registrationmail.registration;

import java.util.UUID;

public record RegistrationResponse(UUID registrationId, String status, String message) {
}
