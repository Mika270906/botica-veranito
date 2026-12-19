package botica.model.reporte;

/** Balance de un medicamento controlado en un periodo (saldo inicial, entradas, salidas y saldo final). */
public record BalanceControlado(int idMedicamento, String medicamento, int saldoInicial, int entradas,
                                int salidas, int bajas, int saldoFinal, int vendidoHoy, int vendidoMes,
                                int stockSistema) {
}
