package botica.controller;

import botica.model.reporte.ResumenComprobantes;
import botica.repository.ReporteEnviosRepository;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/** Reportes para SUNAT, DIGEMID e inventario. Solo se exportan a Excel (CSV): la app no envía nada. */
public class ReporteEnviosController {

    private final ReporteEnviosRepository repositorio;

    public ReporteEnviosController(ReporteEnviosRepository repositorio) {
        this.repositorio = repositorio;
    }

    public ResumenComprobantes resumenBoletasDia(LocalDate dia) { return repositorio.resumenBoletasDia(dia); }

    public List<String[]> boletasDelDia(LocalDate dia) { return repositorio.boletasDelDia(dia); }

    public ResumenComprobantes resumenMes(YearMonth mes) { return repositorio.resumenMes(mes); }

    public List<String[]> registroVentasMes(YearMonth mes) { return repositorio.registroVentasMes(mes); }

    public List<YearMonth> mesesConComprobantes() { return repositorio.mesesConComprobantes(); }

    public List<String[]> preciosDigemid() { return repositorio.preciosDigemid(); }

    public List<String[]> lotesYVencimientos() { return repositorio.lotesYVencimientos(); }
}
