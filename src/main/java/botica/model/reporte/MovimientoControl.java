package botica.model.reporte;

import java.time.LocalDateTime;

/**
 * Una línea del libro de control de un medicamento controlado: entrada, venta o baja,
 * con la cantidad y el saldo del medicamento después del movimiento.
 */
public record MovimientoControl(LocalDateTime fecha, int idMedicamento, String medicamento, String tipo,
                                int cantidad, int saldo, String lote, String comprobante,
                                String paciente, String dni, String medico, String cmp,
                                boolean recetaRetenida, String usuario) {
}
