package um.edu.ar.turnos_programacion2.infrastructure.web.reservation;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import um.edu.ar.turnos_programacion2.application.reservation.StartReservationUseCase;
import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationProcess;

@RestController
@RequestMapping("/api/reservations")
public class ReservationController {

    private final StartReservationUseCase startReservation;

    public ReservationController(StartReservationUseCase startReservation) {
        this.startReservation = startReservation;
    }

    @PostMapping
    public ResponseEntity<StartReservationResponse> start(
        @Valid @RequestBody StartReservationRequest request,
        @AuthenticationPrincipal Jwt jwt
    ) {
        Object userIdClaim = jwt.getClaim("user_id");
        long ownerUserId;
        try {
            ownerUserId = Long.parseLong(userIdClaim.toString());
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("The access token has no valid user_id.");
        }

        ReservationProcess process = startReservation.start(
            ownerUserId,
            request.professionalId(),
            request.date(),
            request.startTime(),
            request.patientFirstName(),
            request.patientLastName(),
            jwt.getTokenValue()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(StartReservationResponse.from(process));
    }
}
