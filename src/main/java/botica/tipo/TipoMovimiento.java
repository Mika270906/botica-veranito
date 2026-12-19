package botica.tipo;

public enum TipoMovimiento {
    ENTRADA("Entrada"),
    SALIDA("Salida"),
    BAJA("Baja");

    private final String etiqueta;

    TipoMovimiento(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() { return etiqueta; }

    // Convierte el texto de MySQL ("Entrada") al enum
    public static TipoMovimiento desdeTexto(String texto) {
        for (TipoMovimiento t : values()) {
            if (t.etiqueta.equalsIgnoreCase(texto)) {
                return t;
            }
        }
        throw new IllegalArgumentException("Tipo de movimiento desconocido: " + texto);
    }
}