package um.edu.ar.turnos_programacion2.application.availability;

public class ProfessionalUnavailableException extends RuntimeException {

    private final String code;

    public ProfessionalUnavailableException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
