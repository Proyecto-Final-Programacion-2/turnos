package um.edu.ar.turnos_programacion2.infrastructure.integration.kafka;

import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;
import um.edu.ar.turnos_programacion2.application.reservation.PhoneSubmissionPort;
import um.edu.ar.turnos_programacion2.domain.reservation.AdditionalInformationSubmittedEvent;

@Component
@ConditionalOnExpression(
    "'${app.catedra.kafka.bootstrap-servers:}' == '' "
        + "or '${app.catedra.kafka.appointment-phone-topic:}' == ''"
)
public class DisabledPhoneSubmissionAdapter implements PhoneSubmissionPort {

    @Override
    public void publish(AdditionalInformationSubmittedEvent event) {
        throw new IllegalStateException(
            "CATEDRA_KAFKA_APPOINTMENT_PHONE_TOPIC is not configured."
        );
    }
}
