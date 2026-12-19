package botica.exception;

public class AnulacionInvalidaException extends RuntimeException {
    public AnulacionInvalidaException(String mensaje) {
        super(mensaje);
    }
}