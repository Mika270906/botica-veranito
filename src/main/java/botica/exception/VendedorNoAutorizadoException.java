package botica.exception;

public class VendedorNoAutorizadoException extends RuntimeException {
    public VendedorNoAutorizadoException(String mensaje) {
        super(mensaje);
    }
}