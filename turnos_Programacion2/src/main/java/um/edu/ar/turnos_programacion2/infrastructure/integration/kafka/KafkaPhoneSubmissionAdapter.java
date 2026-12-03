package um.edu.ar.turnos_programacion2.infrastructure.integration.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import um.edu.ar.turnos_programacion2.application.reservation.PhoneSubmissionPort;
import um.edu.ar.turnos_programacion2.domain.reservation.AdditionalInformationSubmittedEvent;

@Component
@ConditionalOnExpression(
    "'${app.catedra.kafka.bootstrap-servers:}' != '' "
        + "and '${app.catedra.kafka.appointment-phone-topic:}' != ''"
)
public class KafkaPhoneSubmissionAdapter implements PhoneSubmissionPort {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final TurnosKafkaProperties properties;

    public KafkaPhoneSubmissionAdapter(
        KafkaTemplate<String, String> turnosKafkaTemplate,
        ObjectMapper objectMapper,
        TurnosKafkaProperties properties
    ) {
        this.kafkaTemplate = turnosKafkaTemplate;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Override
    public void publish(AdditionalInformationSubmittedEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(
                properties.appointmentPhoneTopic(),
                event.reservationProcessId(),
                payload
            ).get();
        } catch (Exception exception) {
            throw new IllegalStateException("Could not publish phone submission.", exception);
        }
    }
}
