package botica.tipo;

public enum EstadoVenta {
    PENDIENTE("Pendiente"),
    VALIDADA("Validada"),
    RECHAZADA("Rechazada"),
    ANULADA("Anulada"),
    ABANDONADA("Abandonada");

    private final String etiqueta;

    EstadoVenta(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() { return etiqueta; }

    // Convierte el texto de MySQL ("Validada") al enum
    public static EstadoVenta desdeTexto(String texto) {
        for (EstadoVenta e : values()) {
            if (e.etiqueta.equalsIgnoreCase(texto)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Estado de venta desconocido: " + texto);
    }
}