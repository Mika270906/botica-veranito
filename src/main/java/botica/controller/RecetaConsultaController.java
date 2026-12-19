package botica.controller;

import botica.exception.VendedorNoAutorizadoException;
import botica.model.receta.RecetaRetenida;
import botica.service.RecetaConsultaService;
import java.time.LocalDate;
import java.util.List;

public class RecetaConsultaController {

    private final RecetaConsultaService recetaConsultaService;
    private final SesionController sesionController;

    public RecetaConsultaController(RecetaConsultaService recetaConsultaService,
                                    SesionController sesionController) {
        this.recetaConsultaService = recetaConsultaService;
        this.sesionController = sesionController;
    }

    public List<RecetaRetenida> listarTodas() {
        exigirSesion();
        return recetaConsultaService.listarTodas(sesionController.getUsuarioActual());
    }

    public String[] detalle(int idReceta) {
        exigirSesion();
        return recetaConsultaService.detalle(sesionController.getUsuarioActual(), idReceta);
    }

    private void exigirSesion() {
        if (!sesionController.haySesion()) {
            throw new VendedorNoAutorizadoException("Inicia sesión primero");
        }
    }

    public List<RecetaRetenida> consultar(String dni, Integer idReceta, LocalDate fecha) {
        if (!sesionController.haySesion()) {
            throw new VendedorNoAutorizadoException("Inicia sesión primero");
        }
        return recetaConsultaService.consultar(sesionController.getUsuarioActual(), dni, idReceta, fecha);
    }
}