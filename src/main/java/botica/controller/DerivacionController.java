package botica.controller;

import botica.model.catalogo.Medicamento;
import botica.model.persona.Cliente;
import botica.model.receta.Receta;
import botica.model.reporte.QuimicoTurno;
import botica.model.reporte.VentaDerivada;
import botica.service.DerivacionService;
import java.time.LocalDate;
import java.util.List;

/** Ventas de controlados derivadas al Químico de turno. */
public class DerivacionController {
    private final DerivacionService derivacionService;
    private final SesionController sesionController;

    public DerivacionController(DerivacionService derivacionService, SesionController sesionController) {
        this.derivacionService = derivacionService;
        this.sesionController = sesionController;
    }

    public List<QuimicoTurno> quimicosEnTurno() {
        return derivacionService.quimicosEnTurno();
    }

    public boolean usuarioEnTurno() {
        return derivacionService.estaEnTurno(sesionController.getUsuarioActual());
    }

    public int derivar(Cliente cliente, Medicamento medicamento, int cantidad) {
        return derivacionService.derivar(sesionController.getUsuarioActual(), cliente, medicamento, cantidad);
    }

    public List<VentaDerivada> listarParaQuimico() {
        return derivacionService.listarParaQuimico(sesionController.getUsuarioActual());
    }

    public List<VentaDerivada> listarPorCobrar() {
        return derivacionService.listarPorCobrar(sesionController.getUsuarioActual());
    }

    public List<VentaDerivada> listarHistorial() {
        return derivacionService.listarHistorial(sesionController.getUsuarioActual());
    }

    public VentaDerivada buscar(int idVenta) {
        return derivacionService.buscar(idVenta);
    }

    public List<VentaDerivada> listarMias() {
        return derivacionService.listarDeEmpleado(sesionController.getUsuarioActual());
    }

    public Receta autorizar(int idVenta, String nombreMedico, String colegiaturaMedico, LocalDate fechaEmision,
                            boolean firmaSello, String indicaciones) {
        return derivacionService.autorizar(sesionController.getUsuarioActual(), idVenta, nombreMedico,
                colegiaturaMedico, fechaEmision, firmaSello, indicaciones);
    }

    public void rechazar(int idVenta, String motivo) {
        derivacionService.rechazar(sesionController.getUsuarioActual(), idVenta, motivo);
    }

    public void quitar(int idVenta) {
        derivacionService.quitar(sesionController.getUsuarioActual(), idVenta);
    }

    public Receta recetaDe(VentaDerivada v) {
        return derivacionService.recetaDe(v);
    }

    public void cerrar(int idVenta) {
        derivacionService.cerrar(idVenta);
    }
}
