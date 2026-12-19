package botica.model.reporte;

import java.time.LocalDateTime;

/** Un ingreso de mercadería completo (un comprobante del proveedor), resumido para las notificaciones. */
public record RecepcionResumen(int idRecepcion, LocalDateTime fecha, String proveedor, String comprobante,
                               int productos, int unidades, String empleado) {
}
