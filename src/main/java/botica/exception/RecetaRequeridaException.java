package botica.exception;

public class RecetaRequeridaException extends RuntimeException {
    public RecetaRequeridaException(String mensaje) {
        super(mensaje);
    }
}