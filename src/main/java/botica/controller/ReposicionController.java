package botica.controller;

import botica.model.reporte.LineaReposicion;
import botica.model.reporte.ReporteDiario;
import botica.model.reporte.SolicitudGuardada;
import botica.service.ReposicionService;
import java.util.List;

public class ReposicionController {

    private final ReposicionService reposicionService;

    public ReposicionController(ReposicionService reposicionService) {
        this.reposicionService = reposicionService;
    }

    public List<LineaReposicion> listarAReponer() {
        return reposicionService.listarAReponer();
    }

    public void sincronizar(Integer idEmpleado, boolean forzar) {
        reposicionService.sincronizar(idEmpleado, forzar);
    }

    public List<SolicitudGuardada> listarAbiertas() {
        return reposicionService.listarAbiertas();
    }

    public boolean marcarPedido(int idSolicitud, int idProveedor) {
        return reposicionService.marcarPedido(idSolicitud, idProveedor);
    }

    public void generarReporteDiario(Integer idEmpleado) {
        reposicionService.generarReporteDiario(idEmpleado);
    }

    public boolean generarReporteDiarioSiFalta(Integer idEmpleado) {
        return reposicionService.generarReporteDiarioSiFalta(idEmpleado);
    }

    public List<ReporteDiario> listarReportesDiarios() {
        return reposicionService.listarReportesDiarios();
    }
}
