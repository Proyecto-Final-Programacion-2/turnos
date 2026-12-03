package um.edu.ar.turnos_programacion2.infrastructure.web.reservation;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import um.edu.ar.turnos_programacion2.application.reservation.ListOwnReservationsUseCase;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/reservations")
public class OwnReservationsController {

    private final ListOwnReservationsUseCase listOwnReservations;

    public OwnReservationsController(ListOwnReservationsUseCase listOwnReservations) {
        this.listOwnReservations = listOwnReservations;
    }

    @GetMapping
    public OwnAppointmentsResponse list(
        @RequestParam(required = false) String status,
        @RequestParam(required = false) LocalDate from,
        @RequestParam(required = false) LocalDate to,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @AuthenticationPrincipal Jwt jwt
    ) {
        long ownerUserId;
        try {
            ownerUserId = Long.parseLong(jwt.getClaim("user_id").toString());
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("The access token has no valid user_id.");
        }
        return OwnAppointmentsResponse.from(
            listOwnReservations.list(ownerUserId, status, from, to, page, size)
        );
    }
}
