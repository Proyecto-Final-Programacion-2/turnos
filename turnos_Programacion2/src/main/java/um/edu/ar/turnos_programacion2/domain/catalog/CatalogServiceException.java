package um.edu.ar.turnos_programacion2.domain.catalog;

public class CatalogServiceException extends RuntimeException {

    public enum Kind {
        UNAVAILABLE,
        INVALID_RESPONSE,
        UNAUTHORIZED,
        INVALID_REQUEST,
        UPSTREAM_ERROR
    }

    private final Kind kind;

    public CatalogServiceException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public CatalogServiceException(Kind kind, String message, Throwable cause) {
        super(message, cause);
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
