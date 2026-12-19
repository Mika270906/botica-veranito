package botica.service;

import botica.model.reporte.BalanceControlado;
import botica.model.reporte.MovimientoControl;
import botica.repository.LibroControlRepository.KardexControlado;
import botica.service.LibroControlService.LibroMes;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LibroControlServiceTest {

    private static final LocalDateTime INICIO_NOV = LocalDateTime.of(2026, 11, 1, 0, 0);
    private static final LocalDate HOY = LocalDate.of(2026, 11, 26);

    private static KardexControlado mov(int dia, int mes, int lote, String tipo, int cant, int saldoLote) {
        return new KardexControlado(LocalDateTime.of(2026, mes, dia, 9, 0), lote, 10, "Clonazepam 2 mg", tipo,
                cant, saldoLote, "L" + lote, tipo.equals("Salida"), null, null, null, null, null, false, "Q.F.");
    }

    private static LibroMes armar(List<KardexControlado> kardex) {
        Map<Integer, String> controlados = new LinkedHashMap<>();
        controlados.put(10, "Clonazepam 2 mg");
        return LibroControlService.armarLibro("2026-11", kardex, Map.of(), controlados, Map.of(10, 65),
                INICIO_NOV, HOY);
    }

    @Test
    void elSaldoFinalDelMesAnteriorEsElSaldoInicial() {
        LibroMes libro = armar(List.of(
                mov(5, 10, 1, "Entrada", 30, 30),
                mov(20, 10, 1, "Salida", 10, 20)));
        BalanceControlado b = libro.balance().get(0);
        assertEquals(20, b.saldoInicial());
        assertEquals(20, b.saldoFinal());
        assertTrue(libro.movimientos().isEmpty());
    }

    @Test
    void elSaldoSumaTodosLosLotesDelMedicamento() {
        LibroMes libro = armar(List.of(
                mov(5, 10, 1, "Entrada", 30, 30),
                mov(20, 10, 1, "Salida", 10, 20),
                mov(3, 11, 2, "Entrada", 50, 50),
                mov(26, 11, 1, "Salida", 5, 15)));
        List<MovimientoControl> m = libro.movimientos();
        assertEquals(2, m.size());
        assertEquals(70, m.get(0).saldo());   // 20 del lote 1 + 50 del lote 2
        assertEquals(65, m.get(1).saldo());
        assertEquals("Venta", m.get(1).tipo());
    }

    @Test
    void balanceDelMesCuadra() {
        BalanceControlado b = armar(List.of(
                mov(5, 10, 1, "Entrada", 30, 30),
                mov(3, 11, 2, "Entrada", 50, 50),
                mov(10, 11, 1, "Baja", 2, 28),
                mov(26, 11, 1, "Salida", 5, 23))).balance().get(0);
        assertEquals(30, b.saldoInicial());
        assertEquals(50, b.entradas());
        assertEquals(5, b.salidas());
        assertEquals(2, b.bajas());
        assertEquals(73, b.saldoFinal());
        assertEquals(5, b.vendidoHoy());
        assertEquals(5, b.vendidoMes());
    }
}
