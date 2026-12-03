package um.edu.ar.turnos_programacion2.infrastructure.integration.kafka;

import com.fasterxml.jackson.core.JsonProcessingException;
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
public class AdditionalInformationRequestedListener {

    private final ObjectMapper objectMapper;
    private final PhoneRequestService phoneRequestService;

    public AdditionalInformationRequestedListener(
        ObjectMapper objectMapper,
        PhoneRequestService phoneRequestService
    ) {
        this.objectMapper = objectMapper;
        this.phoneRequestService = phoneRequestService;
    }

    @KafkaListener(
        topics = "${app.catedra.kafka.appointment-actions-topic}",
        groupId = "${app.catedra.kafka.consumer-group-id}",
        containerFactory = "turnosKafkaListenerContainerFactory"
    )
    public void onAdditionalInformationRequested(
        ConsumerRecord<String, String> record,
        Acknowledgment acknowledgment
    ) {
        AdditionalInformationRequestedEvent event = parseEvent(record.value());
        if (!event.reservationProcessId().equals(record.key())) {
            throw new IllegalArgumentException(
                "AdditionalInformationRequested Kafka key must match reservationProcessId."
            );
        }
        phoneRequestService.process(event);
        acknowledgment.acknowledge();
    }

    private AdditionalInformationRequestedEvent parseEvent(String payload) {
        try {
            return objectMapper.readValue(payload, AdditionalInformationRequestedEvent.class);
        } catch (JsonProcessingException | IllegalArgumentException exception) {
            throw new IllegalArgumentException(
                "AdditionalInformationRequested payload is invalid.",
                exception
            );
        }
    }
}
