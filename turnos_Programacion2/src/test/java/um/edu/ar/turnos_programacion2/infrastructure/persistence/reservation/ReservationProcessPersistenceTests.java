package um.edu.ar.turnos_programacion2.infrastructure.persistence.reservation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import um.edu.ar.turnos_programacion2.domain.reservation.AdditionalInformationRequestedEvent;
import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationProcess;
import um.edu.ar.turnos_programacion2.domain.reservation.model.ReservationStatus;
import um.edu.ar.turnos_programacion2.domain.reservation.port.out.ReservationProcessRepository;
import um.edu.ar.turnos_programacion2.domain.reservation.exception.ReservationOwnerMismatchException;
import um.edu.ar.turnos_programacion2.domain.user.model.UserAccount;
import um.edu.ar.turnos_programacion2.domain.user.port.out.UserAccountRepository;
import um.edu.ar.turnos_programacion2.infrastructure.persistence.user.SpringDataUserAccountRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
// Comprueba migraciones, conversion JPA/dominio y aislamiento por propietario con H2.
class ReservationProcessPersistenceTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private SpringDataUserAccountRepository userAccountRepository;

    @Autowired
    private UserAccountRepository userAccountPort;

    @Autowired
    private SpringDataReservationProcessRepository springDataRepository;

    @Autowired
    private ReservationProcessRepository reservationProcessRepository;

    @Autowired
    private JpaReservationOutcomeStore reservationOutcomeStore;

    @Autowired
    private JpaPhoneRequestStore phoneRequestStore;

    @Autowired
    private SpringDataProcessedTurnosEventRepository processedEventRepository;

    @BeforeEach
    void cleanDatabase() {
        processedEventRepository.deleteAll();
        springDataRepository.deleteAll();
        userAccountRepository.deleteAll();
    }

    @Test
    // Un proceso solo se recupera con su usuario y no admite el ID externo de otra cuenta.
    void persistsReservationProcessWithItsOwnerAndExternalIdentifiers() throws Exception {
        register("alice", "alice@example.com");
        register("bob", "bob@example.com");

        var alice = userAccountRepository.findByLogin("alice").orElseThrow();
        var bob = userAccountRepository.findByLogin("bob").orElseThrow();
        UserAccount aliceAccount = userAccountPort.findByLogin("alice").orElseThrow();
        assertThat(alice.getExternalPatientId()).isNotEqualTo(bob.getExternalPatientId());
        Instant now = Instant.parse("2026-11-19T12:00:00Z");
        ReservationProcess process = ReservationProcess.held(
            aliceAccount,
            "hold-alice",
            "process-alice",
            15L,
            LocalDate.parse("2026-11-20"),
            LocalTime.parse("09:30"),
            LocalTime.parse("10:00"),
            now.plusSeconds(600),
            now
        );

        ReservationProcess saved = reservationProcessRepository.save(process);

        assertThat(saved.id()).isNotNull();
        assertThat(saved.ownerUserId()).isEqualTo(alice.getId());
        assertThat(saved.externalPatientId()).isEqualTo(alice.getExternalPatientId());
        assertThat(saved.status()).isEqualTo(ReservationStatus.HELD);
        assertThat(saved.reservationId()).isNull();
        assertThat(reservationProcessRepository.findByProcessIdAndOwner("process-alice", alice.getId()))
            .contains(saved);
        assertThat(reservationProcessRepository.findByProcessIdAndOwner("process-alice", bob.getId()))
            .isEmpty();

        ReservationProcess wrongPatient = new ReservationProcess(
            null,
            alice.getId(),
            bob.getExternalPatientId(),
            "hold-wrong-owner",
            "process-wrong-owner",
            null,
            15L,
            LocalDate.parse("2026-11-20"),
            LocalTime.parse("09:30"),
            LocalTime.parse("10:00"),
            ReservationStatus.HELD,
            now.plusSeconds(600),
            now,
            now,
            null,
            null
        );
        assertThatThrownBy(() -> reservationProcessRepository.save(wrongPatient))
            .isInstanceOf(ReservationOwnerMismatchException.class)
            .hasMessage("externalPatientId does not belong to ownerUserId");
    }

    @Test
    void finalConfirmedStateCannotBeReopenedByLaterExpiredOutcome() throws Exception {
        register("alice", "alice@example.com");
        var alice = userAccountPort.findByLogin("alice").orElseThrow();
        Instant now = Instant.parse("2026-12-03T12:00:00Z");
        ReservationProcess saved = reservationProcessRepository.save(ReservationProcess.held(
            alice,
            "hold-final-state",
            "process-final-state",
            15L,
            LocalDate.parse("2026-12-07"),
            LocalTime.parse("09:30"),
            LocalTime.parse("10:00"),
            now.plusSeconds(600),
            now
        ));

        ReservationProcessJpaEntity entity =
            springDataRepository.findByReservationProcessId(saved.reservationProcessId()).orElseThrow();
        entity.associatePhoneRequest("request-final-state");
        entity.applyOutcome(ReservationStatus.CONFIRMED);
        entity.reconcileStatus(ReservationStatus.EXPIRED);
        springDataRepository.saveAndFlush(entity);

        assertThat(springDataRepository.findByReservationProcessId(saved.reservationProcessId())
                .orElseThrow().toDomain().status())
            .isEqualTo(ReservationStatus.CONFIRMED);
    }

    @Test
    void outcomeEventIsPersistedOnceAndDuplicateHasNoEffect() throws Exception {
        register("alice", "alice@example.com");
        var alice = userAccountPort.findByLogin("alice").orElseThrow();
        Instant now = Instant.parse("2026-12-03T12:00:00Z");
        ReservationProcess saved = reservationProcessRepository.save(ReservationProcess.held(
            alice,
            "hold-duplicate-outcome",
            "process-duplicate-outcome",
            15L,
            LocalDate.parse("2026-12-07"),
            LocalTime.parse("09:30"),
            LocalTime.parse("10:00"),
            now.plusSeconds(600),
            now
        ));
        ReservationProcessJpaEntity entity =
            springDataRepository.findByReservationProcessId(saved.reservationProcessId()).orElseThrow();
        entity.associatePhoneRequest("request-duplicate-outcome");
        springDataRepository.saveAndFlush(entity);

        reservationOutcomeStore.apply(
            "outcome-confirmed-1",
            "AppointmentConfirmed",
            saved.reservationProcessId(),
            saved.holdId(),
            "request-duplicate-outcome",
            ReservationStatus.CONFIRMED,
            8251L
        );
        reservationOutcomeStore.apply(
            "outcome-confirmed-1",
            "AppointmentConfirmed",
            saved.reservationProcessId(),
            saved.holdId(),
            "request-duplicate-outcome",
            ReservationStatus.CONFIRMED,
            8251L
        );

        assertThat(processedEventRepository.existsById("outcome-confirmed-1")).isTrue();
        assertThat(processedEventRepository.count()).isEqualTo(1);
        ReservationProcessJpaEntity persisted =
            springDataRepository.findByReservationProcessId(saved.reservationProcessId()).orElseThrow();
        assertThat(persisted.toDomain().status()).isEqualTo(ReservationStatus.CONFIRMED);
        assertThat(persisted.toDomain().reservationId()).isEqualTo(8251L);
    }

    @Test
    void phoneRequestAcceptsNanosecondTimestampPrecisionBeyondPostgresMicroseconds() throws Exception {
        register("alice", "alice@example.com");
        var alice = userAccountPort.findByLogin("alice").orElseThrow();
        Instant now = Instant.parse("2026-12-03T12:00:00Z");
        ReservationProcess saved = reservationProcessRepository.save(ReservationProcess.held(
            alice,
            "hold-phone-request-precision",
            "process-phone-request-precision",
            15L,
            LocalDate.parse("2026-12-07"),
            LocalTime.parse("09:30"),
            LocalTime.parse("10:00"),
            now.plusSeconds(600),
            now
        ));
        AdditionalInformationRequestedEvent event = new AdditionalInformationRequestedEvent(
            "request-phone-precision",
            "AdditionalInformationRequested",
            saved.reservationProcessId(),
            saved.holdId(),
            "PHONE_NUMBER",
            "Enter a phone number to continue.",
            saved.expiresAt().minusNanos(223),
            now.plusSeconds(1),
            1
        );

        phoneRequestStore.process(event);

        ReservationProcessJpaEntity persisted =
            springDataRepository.findByReservationProcessId(saved.reservationProcessId()).orElseThrow();
        assertThat(persisted.getRequestEventId()).isEqualTo(event.eventId());
        assertThat(processedEventRepository.existsById(event.eventId())).isTrue();
    }

    @Test
    void phoneRequestRejectsExpiryMismatchBeyondDatabaseTimestampPrecision() throws Exception {
        register("alice", "alice@example.com");
        var alice = userAccountPort.findByLogin("alice").orElseThrow();
        Instant now = Instant.parse("2026-12-03T12:00:00Z");
        ReservationProcess saved = reservationProcessRepository.save(ReservationProcess.held(
            alice,
            "hold-phone-request-mismatch",
            "process-phone-request-mismatch",
            15L,
            LocalDate.parse("2026-12-07"),
            LocalTime.parse("09:30"),
            LocalTime.parse("10:00"),
            now.plusSeconds(600),
            now
        ));
        AdditionalInformationRequestedEvent event = new AdditionalInformationRequestedEvent(
            "request-phone-mismatch",
            "AdditionalInformationRequested",
            saved.reservationProcessId(),
            saved.holdId(),
            "PHONE_NUMBER",
            "Enter a phone number to continue.",
            saved.expiresAt().plusNanos(2_000),
            now.plusSeconds(1),
            1
        );

        assertThatThrownBy(() -> phoneRequestStore.process(event))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("does not match");
        assertThat(processedEventRepository.existsById(event.eventId())).isFalse();
    }

    private void register(String login, String email) throws Exception {
        mockMvc.perform(post("/api/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "login": "%s",
                      "password": "secure-password",
                      "firstName": "Test",
                      "lastName": "User",
                      "email": "%s"
                    }
                    """.formatted(login, email)))
            .andExpect(status().isCreated());
    }
}
