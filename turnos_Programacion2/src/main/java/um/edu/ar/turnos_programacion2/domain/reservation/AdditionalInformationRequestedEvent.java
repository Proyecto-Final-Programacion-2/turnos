package um.edu.ar.turnos_programacion2.domain.reservation;

import java.time.Instant;
import java.util.Objects;

public record AdditionalInformationRequestedEvent(
    String eventId,
    String eventType,
    String reservationProcessId,
    String holdId,
    String requiredField,
    String message,
    Instant expiresAt,
    Instant occurredAt,
    int schemaVersion
) {
    public AdditionalInformationRequestedEvent {
        requireText(eventId, "eventId");
        if (!"AdditionalInformationRequested".equals(eventType)) {
            throw new IllegalArgumentException("eventType must be AdditionalInformationRequested.");
        }
        requireText(reservationProcessId, "reservationProcessId");
        requireText(holdId, "holdId");
        if (!"PHONE_NUMBER".equals(requiredField)) {
            throw new IllegalArgumentException("requiredField must be PHONE_NUMBER.");
        }
        requireText(message, "message");
        Objects.requireNonNull(expiresAt, "expiresAt is required.");
        Objects.requireNonNull(occurredAt, "occurredAt is required.");
        if (schemaVersion != 1) {
            throw new IllegalArgumentException("Unsupported AdditionalInformationRequested schemaVersion.");
        }
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }
    }
}
