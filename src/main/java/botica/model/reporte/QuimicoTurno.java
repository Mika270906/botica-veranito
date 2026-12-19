package botica.model.reporte;

import java.time.LocalTime;

/** Químico que marcó su entrada hoy y todavía no marcó su salida (vista v_quimicos_en_turno). */
public record QuimicoTurno(int idEmpleado, String nombre, LocalTime horaEntrada) {
}
