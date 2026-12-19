package botica.service;

import botica.model.reporte.LineaReposicion;
import botica.model.reporte.ReporteDiario;
import botica.model.reporte.SolicitudGuardada;
import botica.repository.ReporteDiarioRepository;
import botica.repository.ReporteRepository;
import botica.repository.SolicitudReposicionRepository;
import java.util.List;

/** Medicamentos en el stock mínimo o agotados y sus solicitudes de reposición guardadas en MySQL. */
public class ReposicionService {

    // Para no repetir las consultas si varias pantallas piden actualizar casi al mismo tiempo
    private static final long ESPERA_MS = 5000;
    private static long ultimaSincronizacion = 0;

    private final ReporteRepository reporteRepository;
    private final SolicitudReposicionRepository solicitudRepository;
    private final ReporteDiarioRepository reporteDiarioRepository;

    public ReposicionService(ReporteRepository reporteRepository, SolicitudReposicionRepository solicitudRepository,
                             ReporteDiarioRepository reporteDiarioRepository) {
        this.reporteRepository = reporteRepository;
        this.solicitudRepository = solicitudRepository;
        this.reporteDiarioRepository = reporteDiarioRepository;
    }

    public List<LineaReposicion> listarAReponer() {
        return reporteRepository.listarStockMinimo();
    }

    /**
     * Crea la solicitud de cada medicamento que llegó al mínimo (si no tiene una abierta) y cierra las que
     * ya se resolvieron. Con forzar = false se omite si se actualizó hace menos de 5 segundos.
     */
    public synchronized void sincronizar(Integer idEmpleado, boolean forzar) {
        long ahora = System.currentTimeMillis();
        if (!forzar && ahora - ultimaSincronizacion < ESPERA_MS) {
            return;
        }
        solicitudRepository.sincronizar(idEmpleado);
        ultimaSincronizacion = System.currentTimeMillis();
    }

    public List<SolicitudGuardada> listarAbiertas() {
        return solicitudRepository.listarAbiertas();
    }

    public boolean marcarPedido(int idSolicitud, int idProveedor) {
        if (idProveedor <= 0) {
            throw new botica.exception.DatosInvalidosException("Elige el proveedor del pedido");
        }
        return solicitudRepository.marcarPedido(idSolicitud, idProveedor);
    }

    /** RF16: genera (o actualiza) el consolidado del día con el stock real. */
    public void generarReporteDiario(Integer idEmpleado) {
        sincronizar(idEmpleado, true);
        reporteDiarioRepository.generar(idEmpleado);
    }

    /** Se llama al ingresar el Administrador: si hoy todavía no hay reporte, se genera solo. */
    public boolean generarReporteDiarioSiFalta(Integer idEmpleado) {
        if (reporteDiarioRepository.existeHoy()) {
            return false;
        }
        generarReporteDiario(idEmpleado);
        return true;
    }

    public List<ReporteDiario> listarReportesDiarios() {
        return reporteDiarioRepository.listar(30);
    }
}
