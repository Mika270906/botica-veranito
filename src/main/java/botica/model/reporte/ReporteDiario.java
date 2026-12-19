package botica.model.reporte;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Una fila de la tabla reporte_diario: el consolidado de stock de un día para el Administrador (RF16). */
public record ReporteDiario(LocalDate fecha, LocalDateTime generadoEn, int enMinimo, int agotados,
                            int vencidos, int porVencer, int solicitudesPendientes) {
}
