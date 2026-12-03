package um.edu.ar.turnos_programacion2.domain.reservation;

import java.time.Instant;
import java.util.Map;

public record AdditionalInformationSubmittedEvent(
    String eventId,
    String eventType,
    String groupId,
    String reservationProcessId,
    String holdId,
    String requestEventId,
    Map<String, String> information,
    Instant occurredAt,
    int schemaVersion
) {
    public AdditionalInformationSubmittedEvent {
        requireText(eventId, "eventId");
        if (!"AdditionalInformationSubmitted".equals(eventType)) {
            throw new IllegalArgumentException("eventType must be AdditionalInformationSubmitted.");
        }
        requireText(groupId, "groupId");
        requireText(reservationProcessId, "reservationProcessId");
        requireText(holdId, "holdId");
        requireText(requestEventId, "requestEventId");
        if (information == null || !information.containsKey("phoneNumber")
            || information.get("phoneNumber") == null) {
            throw new IllegalArgumentException("information.phoneNumber is required.");
        }
        if (occurredAt == null) {
            throw new IllegalArgumentException("occurredAt is required.");
        }
        if (schemaVersion != 1) {
            throw new IllegalArgumentException("Unsupported AdditionalInformationSubmitted schemaVersion.");
        }
        information = Map.copyOf(information);
    }

    private static void requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }
    }
}
