package um.edu.ar.turnos_programacion2.application.reservation;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PhoneNumberNormalizerTests {

    private final PhoneNumberNormalizer normalizer = new PhoneNumberNormalizer();

    @Test
    void removesSeparatorsAndKeepsPlusPrefix() {
        assertThat(normalizer.normalize("+54 (261) 555-1234"))
            .isEqualTo("+542615551234");
    }

    @Test
    void rejectsPhoneOutsideContractPattern() {
        assertThatThrownBy(() -> normalizer.normalize("12"))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> normalizer.normalize("++++5492615551234"))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
