package botica.model.reporte;

/** Resumen de boletas y facturas de un periodo, para el reporte de SUNAT. */
public record ResumenComprobantes(int comprobantes, int emitidos, int anulados, double totalEmitido) {
}
