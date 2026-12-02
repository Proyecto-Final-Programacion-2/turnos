package um.edu.ar.turnos_programacion2.infrastructure.web.availability;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import um.edu.ar.turnos_programacion2.application.availability.CalculateAvailabilityUseCase;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/availability")
public class AvailabilityController {

    private final CalculateAvailabilityUseCase calculateAvailability;

    public AvailabilityController(CalculateAvailabilityUseCase calculateAvailability) {
        this.calculateAvailability = calculateAvailability;
    }

    @GetMapping
    public List<AvailableSlotResponse> availability(
        @RequestParam Long professionalId,
        @RequestParam LocalDate from,
        @RequestParam LocalDate to,
        @AuthenticationPrincipal Jwt jwt
    ) {
        String accessToken = jwt.getTokenValue();
        return AvailableSlotResponse.from(
            calculateAvailability.calculate(professionalId, from, to, accessToken)
        );
    }
}
