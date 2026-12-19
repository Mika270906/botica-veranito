package botica.controller;

import botica.model.reporte.ConteoFisico;
import botica.model.reporte.RegistroControl;
import botica.service.LibroControlService;
import botica.service.LibroControlService.LibroMes;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

public class LibroControlController {

    private final LibroControlService libroControlService;
    private final SesionController sesionController;

    public LibroControlController(LibroControlService libroControlService, SesionController sesionController) {
        this.libroControlService = libroControlService;
        this.sesionController = sesionController;
    }

    public List<RegistroControl> consultar(LocalDate desde, LocalDate hasta) {
        return libroControlService.consultar(desde, hasta);
    }

    public List<RegistroControl> consultarDia(LocalDate dia) {
        return libroControlService.consultar(dia);
    }

    public LibroMes libroDelMes(YearMonth mes) {
        return libroControlService.libroDelMes(mes, sesionController.getUsuarioActual());
    }

    public LibroMes libroDelTrimestre(int anio, int trimestre) {
        return libroControlService.libroDelTrimestre(anio, trimestre, sesionController.getUsuarioActual());
    }

    public int registrarConteo(int idMedicamento, int stockFisico, String observacion) {
        return libroControlService.registrarConteo(sesionController.getUsuarioActual(), idMedicamento,
                stockFisico, observacion);
    }

    public List<ConteoFisico> listarConteos() {
        return libroControlService.listarConteos();
    }
}
