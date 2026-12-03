package um.edu.ar.turnos_programacion2.domain.reservation.exception;

public class CatedraReservationException extends RuntimeException {

    public enum Kind {
        UNAUTHORIZED,
        INVALID_REQUEST,
        PROFESSIONAL_NOT_FOUND,
        PROFESSIONAL_DISABLED,
        INVALID_SLOT,
        SLOT_ALREADY_RESERVED,
        SLOT_ALREADY_HELD,
        HOLD_NOT_FOUND,
        HOLD_EXPIRED,
        HOLD_OWNER_MISMATCH,
        EXTERNAL_PATIENT_MISMATCH,
        ALREADY_CONFIRMED,
        UNAVAILABLE,
        UPSTREAM_ERROR
    }

    private final Kind kind;
    private final String code;

    public CatedraReservationException(Kind kind, String code, String message) {
        super(message);
        this.kind = kind;
        this.code = code;
    }

    public CatedraReservationException(Kind kind, String code, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
        this.code = code;
    }

    public Kind kind() {
        return kind;
    }

    public String code() {
        return code;
    }
}
