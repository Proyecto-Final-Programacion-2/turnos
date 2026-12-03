package um.edu.ar.turnos_programacion2.infrastructure.web.reservation;

import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import um.edu.ar.turnos_programacion2.application.reservation.SubmitPhoneUseCase;

@RestController
@RequestMapping("/api/reservations")
public class PhoneController {

    private final SubmitPhoneUseCase submitPhone;
    private final String groupId;

    public PhoneController(
        SubmitPhoneUseCase submitPhone,
        @Value("${app.catedra.group-id:}") String groupId
    ) {
        this.submitPhone = submitPhone;
        this.groupId = groupId;
    }

    @PostMapping("/{reservationProcessId}/phone")
    public ResponseEntity<Void> submit(
        @PathVariable String reservationProcessId,
        @Valid @RequestBody SubmitPhoneRequest request,
        @AuthenticationPrincipal Jwt jwt
    ) {
        long ownerUserId;
        try {
            ownerUserId = Long.parseLong(jwt.getClaim("user_id").toString());
        } catch (RuntimeException exception) {
            throw new IllegalArgumentException("The access token has no valid user_id.");
        }
        submitPhone.submit(
            groupId,
            ownerUserId,
            reservationProcessId,
            request.phoneNumber()
        );
        return ResponseEntity.accepted().build();
    }
}
