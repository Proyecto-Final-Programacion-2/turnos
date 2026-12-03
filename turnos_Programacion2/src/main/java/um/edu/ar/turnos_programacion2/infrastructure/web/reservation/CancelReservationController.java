package um.edu.ar.turnos_programacion2.infrastructure.web.reservation;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import um.edu.ar.turnos_programacion2.application.reservation.CancelOwnReservationUseCase;

@RestController
@RequestMapping("/api/reservations")
public class CancelReservationController {

    private final CancelOwnReservationUseCase cancelReservation;

    public CancelReservationController(CancelOwnReservationUseCase cancelReservation) {
        this.cancelReservation = cancelReservation;
    }

    @PostMapping("/{reservationProcessId}/cancel")
    public ResponseEntity<CancelReservationResponse> cancel(
        @PathVariable String reservationProcessId,
        @Valid @RequestBody(required = false) CancelReservationRequest request,
        @AuthenticationPrincipal Jwt jwt
    ) {
        long ownerUserId;
        try {
            ownerUserId = Long.parseLong(jwt.getClaim("user_id").toString());
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("The access token has no valid user_id.");
        }
        String reason = request == null ? null : request.reason();
        var cancelled = cancelReservation.cancel(
            ownerUserId,
            reservationProcessId,
            reason
        );
        return ResponseEntity.ok(CancelReservationResponse.from(cancelled));
    }
}
