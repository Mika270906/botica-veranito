package botica.service;

import botica.exception.DatosInvalidosException;
import botica.model.reporte.Sustituto;
import botica.repository.SustitutoRepository;
import java.util.List;

public class SustitutoService {

    private final SustitutoRepository sustitutoRepository;

    public SustitutoService(SustitutoRepository sustitutoRepository) {
        this.sustitutoRepository = sustitutoRepository;
    }

    // CU12: mostrar sustitutos disponibles cuando el producto no tiene stock
    public List<Sustituto> buscarSustitutos(int idMedicamento) {
        if (idMedicamento <= 0) {
            throw new DatosInvalidosException("Medicamento no valido");
        }
        return sustitutoRepository.buscarPorMedicamento(idMedicamento);
    }
}