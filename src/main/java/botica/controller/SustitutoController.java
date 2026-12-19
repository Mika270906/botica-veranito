package botica.controller;

import botica.model.reporte.Sustituto;
import botica.service.SustitutoService;
import java.util.List;

public class SustitutoController {

    private final SustitutoService sustitutoService;

    public SustitutoController(SustitutoService sustitutoService) {
        this.sustitutoService = sustitutoService;
    }

    public List<Sustituto> buscarSustitutos(int idMedicamento) {
        return sustitutoService.buscarSustitutos(idMedicamento);
    }
}