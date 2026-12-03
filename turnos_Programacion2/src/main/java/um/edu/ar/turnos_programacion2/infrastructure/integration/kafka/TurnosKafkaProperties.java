package um.edu.ar.turnos_programacion2.infrastructure.integration.kafka;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.catedra.kafka")
public record TurnosKafkaProperties(
    String bootstrapServers,
    String consumerGroupId,
    String appointmentActionsTopic,
    String appointmentPhoneTopic
) {
}
