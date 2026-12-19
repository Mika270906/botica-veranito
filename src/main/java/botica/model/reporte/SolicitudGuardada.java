package botica.model.reporte;

import java.time.LocalDateTime;

/** Una fila de la tabla solicitud_reposicion, con el nombre del medicamento y del empleado que la generó. */
public record SolicitudGuardada(int id, LocalDateTime fecha, int idMedicamento, String medicamento,
                                int stockAlSolicitar, int stockMinimo, int cantidadSugerida, String estado,
                                LocalDateTime fechaPedido, LocalDateTime fechaRecepcion, String empleado,
                                String proveedor) {
}
