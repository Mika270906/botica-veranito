package botica.tipo;

public enum EstadoCaja {
    ABIERTA("Abierta"),
    CERRADA("Cerrada");

    private final String etiqueta;

    EstadoCaja(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }

    public static EstadoCaja desdeTexto(String texto) {
        for (EstadoCaja e : values()) {
            if (e.etiqueta.equalsIgnoreCase(texto)) {
                return e;
            }
        }
        throw new IllegalArgumentException("Estado de caja desconocido: " + texto);
    }
}