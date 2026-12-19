package botica.model.reporte;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Una línea ya guardada de la recepción de mercadería, para el historial. */
public record RecepcionRegistrada(LocalDateTime fecha, String proveedor, String comprobante, String medicamento,
                                  String lote, LocalDate vencimiento, int cantidad, double precioCosto,
                                  String empleado) {
}
