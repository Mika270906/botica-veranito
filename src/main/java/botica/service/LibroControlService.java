package botica.service;

import botica.exception.DatosInvalidosException;
import botica.exception.VendedorNoAutorizadoException;
import botica.model.contrato.IVendedor;
import botica.model.persona.Quimico;
import botica.model.reporte.BalanceControlado;
import botica.model.reporte.ConteoFisico;
import botica.model.reporte.MovimientoControl;
import botica.model.reporte.RegistroControl;
import botica.repository.LibroControlRepository;
import botica.repository.LibroControlRepository.KardexControlado;
import botica.util.Auditoria;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LibroControlService {

    private final LibroControlRepository libroControlRepository;

    public LibroControlService(LibroControlRepository libroControlRepository) {
        this.libroControlRepository = libroControlRepository;
    }

    // CU17: libro de control de medicamentos controlados, entre dos fechas
    public List<RegistroControl> consultar(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null || desde.isAfter(hasta)) {
            throw new DatosInvalidosException("El rango de fechas no es valido");
        }
        return libroControlRepository.listar(desde, hasta);
    }

    // Sobrecarga: un solo dia
    public List<RegistroControl> consultar(LocalDate dia) {
        return consultar(dia, dia);
    }

    /** Resultado del libro de un mes: los movimientos y el saldo inicial de cada controlado. */
    public record LibroMes(String periodo, List<MovimientoControl> movimientos, List<BalanceControlado> balance) {
    }

    /**
     * Libro de control de un mes (observación de la Q.F.): cada movimiento con su cantidad y el saldo
     * que queda; el saldo final de un mes es el saldo inicial del siguiente. RF31: queda en la auditoría.
     */
    public LibroMes libroDelMes(YearMonth mes, IVendedor usuario) {
        return libroDelPeriodo(mes.atDay(1), mes.plusMonths(1).atDay(1), mes.toString(), usuario);
    }

    /** Balance trimestral (DIGEMID): trimestre 1 a 4 del año. */
    public LibroMes libroDelTrimestre(int anio, int trimestre, IVendedor usuario) {
        if (trimestre < 1 || trimestre > 4) {
            throw new DatosInvalidosException("El trimestre debe ser de 1 a 4");
        }
        LocalDate desde = LocalDate.of(anio, (trimestre - 1) * 3 + 1, 1);
        return libroDelPeriodo(desde, desde.plusMonths(3), anio + "-T" + trimestre, usuario);
    }

    private LibroMes libroDelPeriodo(LocalDate desde, LocalDate hasta, String periodo, IVendedor usuario) {
        LibroMes libro = armarLibro(periodo,
                libroControlRepository.listarKardexControlados(hasta.atStartOfDay()),
                libroControlRepository.stockSinKardexPorMedicamento(),
                libroControlRepository.listarControlados(),
                libroControlRepository.stockActualControlados(),
                desde.atStartOfDay(), LocalDate.now());
        Auditoria.registrar(usuario == null ? "desconocido" : "empleado " + usuario.getId(),
                "CONSULTA LIBRO CONTROL", "periodo " + periodo);
        return libro;
    }

    /**
     * Arma el libro sin tocar la base de datos (así se puede probar con JUnit).
     * El kardex guarda el saldo de cada LOTE; el saldo del medicamento es la suma de sus lotes.
     */
    public static LibroMes armarLibro(String periodo, List<KardexControlado> kardex, Map<Integer, Integer> sinKardex,
                                      Map<Integer, String> controlados, Map<Integer, Integer> stockActual,
                                      LocalDateTime desde, LocalDate hoy) {
        Map<Integer, Integer> saldoLote = new HashMap<>();
        Map<Integer, Integer> loteMed = new HashMap<>();
        Map<Integer, Integer> saldoInicial = new HashMap<>();
        Map<Integer, int[]> totales = new HashMap<>();   // entradas, salidas, bajas, vendidoHoy, vendidoMes
        List<MovimientoControl> movimientos = new ArrayList<>();
        boolean inicioTomado = false;

        for (KardexControlado k : kardex) {
            if (!inicioTomado && !k.fecha().isBefore(desde)) {
                guardarSaldos(saldoInicial, saldoLote, loteMed, sinKardex, controlados);
                inicioTomado = true;
            }
            saldoLote.put(k.idLote(), k.saldoLote());
            loteMed.put(k.idLote(), k.idMedicamento());
            if (!inicioTomado) {
                continue;
            }
            int saldoMed = saldoMedicamento(k.idMedicamento(), saldoLote, loteMed, sinKardex);
            int[] t = totales.computeIfAbsent(k.idMedicamento(), x -> new int[5]);
            String tipo;
            switch (k.tipo()) {
                case "Entrada" -> {
                    t[0] += k.cantidad();
                    tipo = k.conVenta() ? "Devolución (anulación)" : "Entrada";
                }
                case "Salida" -> {
                    t[1] += k.cantidad();
                    if (k.fecha().toLocalDate().equals(hoy)) {
                        t[3] += k.cantidad();
                    }
                    if (YearMonth.from(k.fecha()).equals(YearMonth.from(hoy))) {
                        t[4] += k.cantidad();
                    }
                    tipo = "Venta";
                }
                default -> {
                    t[2] += k.cantidad();
                    tipo = "Baja";
                }
            }
            movimientos.add(new MovimientoControl(k.fecha(), k.idMedicamento(), k.medicamento(), tipo,
                    k.cantidad(), saldoMed, k.lote(), nz(k.comprobante()), nz(k.paciente()), nz(k.dni()),
                    nz(k.medico()), nz(k.cmp()), k.conReceta(), nz(k.usuario())));
        }
        if (!inicioTomado) {
            guardarSaldos(saldoInicial, saldoLote, loteMed, sinKardex, controlados);
        }

        List<BalanceControlado> balance = new ArrayList<>();
        for (Map.Entry<Integer, String> c : controlados.entrySet()) {
            int id = c.getKey();
            int[] t = totales.getOrDefault(id, new int[5]);
            int inicial = saldoInicial.getOrDefault(id, 0);
            int fin = inicial + t[0] - t[1] - t[2];
            balance.add(new BalanceControlado(id, c.getValue(), inicial, t[0], t[1], t[2], fin, t[3], t[4],
                    stockActual.getOrDefault(id, 0)));
        }
        return new LibroMes(periodo, movimientos, balance);
    }

    private static void guardarSaldos(Map<Integer, Integer> destino, Map<Integer, Integer> saldoLote,
                                      Map<Integer, Integer> loteMed, Map<Integer, Integer> sinKardex,
                                      Map<Integer, String> controlados) {
        for (Integer idMed : controlados.keySet()) {
            destino.put(idMed, saldoMedicamento(idMed, saldoLote, loteMed, sinKardex));
        }
    }

    private static int saldoMedicamento(int idMed, Map<Integer, Integer> saldoLote, Map<Integer, Integer> loteMed,
                                        Map<Integer, Integer> sinKardex) {
        int suma = sinKardex.getOrDefault(idMed, 0);
        for (Map.Entry<Integer, Integer> e : saldoLote.entrySet()) {
            if (loteMed.get(e.getKey()) == idMed) {
                suma += e.getValue();
            }
        }
        return suma;
    }

    /** Conteo físico del Químico: compara lo contado con el stock del sistema y lo guarda. */
    public int registrarConteo(IVendedor responsable, int idMedicamento, int stockFisico, String observacion) {
        if (!(responsable instanceof Quimico)) {
            throw new VendedorNoAutorizadoException("Solo el Químico Farmacéutico registra el conteo físico");
        }
        if (stockFisico < 0) {
            throw new DatosInvalidosException("El conteo físico no puede ser negativo");
        }
        int sistema = libroControlRepository.stockActualControlados().getOrDefault(idMedicamento, 0);
        libroControlRepository.guardarConteo(idMedicamento, sistema, stockFisico, observacion, responsable.getId());
        Auditoria.registrar("empleado " + responsable.getId(), "CONTEO FISICO",
                "medicamento " + idMedicamento + ": sistema " + sistema + ", fisico " + stockFisico);
        return stockFisico - sistema;
    }

    public List<ConteoFisico> listarConteos() {
        return libroControlRepository.listarConteos(30);
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
