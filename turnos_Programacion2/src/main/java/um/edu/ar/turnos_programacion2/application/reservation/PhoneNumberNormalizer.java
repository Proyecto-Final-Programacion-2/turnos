package um.edu.ar.turnos_programacion2.application.reservation;

import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class PhoneNumberNormalizer {

    private static final Pattern VALID_PHONE =
        Pattern.compile("^\\+?[0-9]{7,15}$");

    public String normalize(String phoneNumber) {
        if (phoneNumber == null) {
            throw new IllegalArgumentException("phoneNumber is required.");
        }
        String normalized = phoneNumber
            .replace(" ", "")
            .replace("-", "")
            .replace("(", "")
            .replace(")", "")
            .replace(".", "");
        if (!VALID_PHONE.matcher(normalized).matches()) {
            throw new IllegalArgumentException(
                "phoneNumber must contain 7 to 15 digits and may start with '+'."
            );
        }
        return normalized;
    }
}
