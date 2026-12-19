package botica.model.catalogo;

/** Medicamento tal como se muestra al recibir mercadería. */
public record ProductoRecepcion(int idMedicamento, String codigo, String nombre, String concentracion,
                                String presentacion, double precioVenta, String registroSanitario) {

    public String descripcion() {
        return nombre + " " + concentracion + " · " + presentacion;
    }

    @Override
    public String toString() {
        return (codigo == null ? "" : codigo + " · ") + descripcion();
    }
}
