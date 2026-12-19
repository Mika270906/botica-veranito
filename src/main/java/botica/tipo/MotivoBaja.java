package botica.tipo;

public enum MotivoBaja {
    VENCIDO("Vencido"),
    EMPAQUE_DETERIORADO("Empaque deteriorado"),
    RETIRO_PREVENTIVO("Retiro preventivo");

    private final String etiqueta;

    MotivoBaja(String etiqueta) {
        this.etiqueta = etiqueta;
    }

    public String getEtiqueta() {
        return etiqueta;
    }
}