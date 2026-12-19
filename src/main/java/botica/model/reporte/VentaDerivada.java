package botica.model.reporte;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Venta con medicamentos controlados que un Técnico o el Administrador derivó al Químico de turno.
 * Se guarda como venta "Pendiente" (sin pagos y sin descontar stock). Cuando el Químico valida la
 * receta, la venta recibe el id de la receta y queda lista para que quien la derivó la cobre.
 */
public record VentaDerivada(int idVenta, LocalDateTime fecha, String estado, int idEmpleado, String derivadaPor,
                            String cargoDerivador, int idCliente, String cliente, String documentoCliente,
                            int idReceta, List<Linea> lineas) {

    /** Un medicamento controlado de la venta derivada. */
    public record Linea(int idMedicamento, String medicamento, String concentracion, int cantidad,
                        double precioUnitario) {

        public String descripcion() {
            return medicamento + (concentracion == null || concentracion.isBlank() ? "" : " " + concentracion);
        }
    }

    public boolean esperandoQuimico() {
        return "Pendiente".equals(estado) && idReceta == 0;
    }

    public boolean autorizada() {
        return "Pendiente".equals(estado) && idReceta > 0;
    }

    public boolean rechazada() {
        return "Rechazada".equals(estado);
    }

    public String estadoTexto() {
        if (rechazada()) {
            return "Rechazada por el Químico";
        }
        return autorizada() ? "Autorizada, lista para cobrar" : "Esperando al Químico";
    }

    public int unidades() {
        return lineas.stream().mapToInt(Linea::cantidad).sum();
    }

    public double total() {
        return lineas.stream().mapToDouble(l -> l.cantidad() * l.precioUnitario()).sum();
    }

    public String resumen() {
        StringBuilder sb = new StringBuilder();
        for (Linea l : lineas) {
            if (sb.length() > 0) {
                sb.append(", ");
            }
            sb.append(l.descripcion()).append(" x").append(l.cantidad());
        }
        return sb.toString();
    }
}
