package um.edu.ar.turnos_programacion2.infrastructure.integration.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import um.edu.ar.turnos_programacion2.application.reservation.PhoneRequestService;
import um.edu.ar.turnos_programacion2.domain.reservation.AdditionalInformationRequestedEvent;

@Component
@ConditionalOnExpression(
    "'${app.catedra.kafka.bootstrap-servers:}' != '' "
        + "and '${app.catedra.kafka.consumer-group-id:}' != '' "
        + "and '${app.catedra.kafka.appointment-actions-topic:}' != ''"
)
public class AppointmentActionsListener {

    private final ObjectMapper objectMapper;
    private final PhoneRequestService phoneRequestService;
    private final ReservationOutcomeListener reservationOutcomeListener;

    public AppointmentActionsListener(
        ObjectMapper objectMapper,
        PhoneRequestService phoneRequestService,
        ReservationOutcomeListener reservationOutcomeListener
    ) {
        this.objectMapper = objectMapper;
        this.phoneRequestService = phoneRequestService;
        this.reservationOutcomeListener = reservationOutcomeListener;
    }

    @KafkaListener(
        topics = "${app.catedra.kafka.appointment-actions-topic}",
        groupId = "${app.catedra.kafka.consumer-group-id}",
        containerFactory = "turnosKafkaListenerContainerFactory"
    )
    public void onAppointmentAction(
        ConsumerRecord<String, String> record,
        Acknowledgment acknowledgment
    ) {
        JsonNode payload = parsePayload(record.value());
        JsonNode eventType = payload.get("eventType");
        if (eventType == null || eventType.asText().isBlank()) {
            throw new IllegalArgumentException("Appointment action eventType is required.");
        }
        if (!"AdditionalInformationRequested".equals(eventType.asText())) {
            reservationOutcomeListener.onReservationOutcome(record, acknowledgment);
            return;
        }

        AdditionalInformationRequestedEvent event = parseRequestedEvent(payload);
        if (!event.reservationProcessId().equals(record.key())) {
            throw new IllegalArgumentException(
                "AdditionalInformationRequested Kafka key must match reservationProcessId."
            );
        }
        phoneRequestService.process(event);
        acknowledgment.acknowledge();
    }

    private JsonNode parsePayload(String payload) {
        try {
            JsonNode parsed = objectMapper.readTree(payload);
            if (parsed == null || !parsed.isObject()) {
                throw new IllegalArgumentException("Appointment action payload must be a JSON object.");
            }
            return parsed;
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException(
                "Appointment action payload is invalid.",
                exception
            );
        }
    }

    private AdditionalInformationRequestedEvent parseRequestedEvent(JsonNode payload) {
        try {
            return objectMapper.treeToValue(payload, AdditionalInformationRequestedEvent.class);
        } catch (JsonProcessingException | IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                "AdditionalInformationRequested payload is invalid.",
                exception
            );
        }
    }
}
