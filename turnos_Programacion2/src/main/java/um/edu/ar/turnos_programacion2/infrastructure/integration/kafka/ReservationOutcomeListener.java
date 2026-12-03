package um.edu.ar.turnos_programacion2.infrastructure.integration.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import um.edu.ar.turnos_programacion2.application.reservation.ReservationOutcomeStore;
import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationStatus;

@Component
@ConditionalOnExpression(
    "'${app.catedra.kafka.bootstrap-servers:}' != '' "
        + "and '${app.catedra.kafka.consumer-group-id:}' != '' "
        + "and '${app.catedra.kafka.appointment-actions-topic:}' != ''"
)
public class ReservationOutcomeListener {

    private final ObjectMapper objectMapper;
    private final ReservationOutcomeStore outcomeStore;

    public ReservationOutcomeListener(
        ObjectMapper objectMapper,
        ReservationOutcomeStore outcomeStore
    ) {
        this.objectMapper = objectMapper;
        this.outcomeStore = outcomeStore;
    }

    @KafkaListener(
        topics = "${app.catedra.kafka.appointment-actions-topic}",
        groupId = "${app.catedra.kafka.consumer-group-id}",
        containerFactory = "turnosKafkaListenerContainerFactory"
    )
    public void onReservationOutcome(
        ConsumerRecord<String, String> record,
        Acknowledgment acknowledgment
    ) {
        try {
            JsonNode payload = objectMapper.readTree(record.value());
            String eventId = required(payload, "eventId");
            String eventType = required(payload, "eventType");
            String reservationProcessId = required(payload, "reservationProcessId");
            String holdId = required(payload, "holdId");
            String requestEventId = required(payload, "requestEventId");
            int schemaVersion = payload.path("schemaVersion").asInt(-1);
            if (schemaVersion != 1) {
                throw new IllegalArgumentException("Unsupported outcome schemaVersion.");
            }
            if (!reservationProcessId.equals(record.key())) {
                throw new IllegalArgumentException("Outcome Kafka key must match reservationProcessId.");
            }
            if (outcomeStore.isEventProcessed(eventId)) {
                acknowledgment.acknowledge();
                return;
            }

            ReservationStatus status = switch (eventType) {
                case "AppointmentConfirmed" -> ReservationStatus.CONFIRMED;
                case "AdditionalInformationRejected" -> ReservationStatus.PHONE_REJECTED;
                case "AppointmentProcessExpired" -> ReservationStatus.EXPIRED;
                case "AppointmentProcessInvalid" -> ReservationStatus.INVALID;
                case "AppointmentCancelled" -> ReservationStatus.CANCELLED;
                default -> null;
            };
            if (status == null) {
                throw new IllegalArgumentException("Outcome eventType is not handled.");
            }
            Long reservationId = payload.has("reservationId")
                && !payload.get("reservationId").isNull()
                ? payload.get("reservationId").asLong()
                : null;
            outcomeStore.apply(
                eventId,
                eventType,
                reservationProcessId,
                holdId,
                requestEventId,
                status,
                reservationId
            );
            acknowledgment.acknowledge();
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalArgumentException("Reservation outcome payload is invalid.", exception);
        }
    }

    private String required(JsonNode payload, String field) {
        JsonNode value = payload.get(field);
        if (value == null || value.isNull() || value.asText().isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }
        return value.asText();
    }
}
