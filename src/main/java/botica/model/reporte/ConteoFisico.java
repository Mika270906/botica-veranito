package botica.model.reporte;

import java.time.LocalDateTime;

/** Conteo físico de un medicamento controlado comparado con el stock del sistema. */
public record ConteoFisico(LocalDateTime fecha, String medicamento, int stockSistema, int stockFisico,
                           int diferencia, String observacion, String empleado) {
}
