package botica.tipo;

public enum EstadoPago {
    APROBADO("Aprobado"),
    RECHAZADO("Rechazado"),
    REEMBOLSADO("Reembolsado");

    private final String etiqueta;

    EstadoPago(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() { return etiqueta; }

    // Convierte el texto de MySQL ("Aprobado") al enum
    public static EstadoPago desdeTexto(String texto) {
        for (EstadoPago e : values()) {
            if (e.etiqueta.equalsIgnoreCase(texto)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Estado de pago desconocido: " + texto);
    }
}