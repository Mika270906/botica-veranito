package botica.controller;

import botica.exception.DatosInvalidosException;
import botica.model.catalogo.Medicamento;
import botica.model.persona.Cliente;
import botica.model.persona.Quimico;
import botica.model.receta.Receta;
import botica.service.RecetaService;
import java.time.LocalDate;

public class RecetaController {
    private final RecetaService recetaService;
    private Receta recetaActual;      // la receta que se está registrando

    public RecetaController(RecetaService recetaService) {
        this.recetaService = recetaService;
    }

    public Receta nuevaReceta(Cliente cliente, Quimico validador, String nombreMedico,
                              String nroColegiaturaMedico, LocalDate fechaEmision,
                              boolean firmaSello) {
        recetaActual = recetaService.nueva(cliente, validador, nombreMedico,
                nroColegiaturaMedico, fechaEmision, firmaSello);
        return recetaActual;
    }

    public void agregarMedicamento(Medicamento medicamento, int cantidad, String indicaciones) {
        exigirReceta();
        recetaService.agregarMedicamento(recetaActual, medicamento, cantidad, indicaciones);
    }

    public Receta guardarReceta() {
        exigirReceta();
        recetaService.guardar(recetaActual);
        Receta guardada = recetaActual;
        recetaActual = null;
        return guardada;
    }

    public void descartarReceta() {
        recetaActual = null;
    }

    public Receta getRecetaActual() {
        return recetaActual;
    }

    private void exigirReceta() {
        if (recetaActual == null) {
            throw new DatosInvalidosException("Primero registra los datos de la receta");
        }
    }
}