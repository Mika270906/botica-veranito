package botica.tipo;

public enum DestinoFinal {
    DESTRUCCION("Destruccion"),
    DEVOLUCION_PROVEEDOR("Devolucion al proveedor");

    private final String etiqueta;

    DestinoFinal(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}