package botica.service;

import botica.exception.DatosInvalidosException;
import botica.exception.RecetaRequeridaException;
import botica.model.catalogo.Medicamento;
import botica.model.persona.Cliente;
import botica.model.persona.Quimico;
import botica.model.receta.DetalleReceta;
import botica.model.receta.Receta;
import botica.repository.RecetaRepository;
import java.time.LocalDate;

public class RecetaService {
    private final RecetaRepository recetaRepository;

    public RecetaService(RecetaRepository recetaRepository) {
        this.recetaRepository = recetaRepository;
    }

    public Receta nueva(Cliente cliente, Quimico quimico, String nombreMedico,
                        String nroColegiaturaMedico, LocalDate fechaEmision, boolean firmaSello) {
        if (cliente == null) {
            throw new DatosInvalidosException("La receta necesita un cliente");
        }
        if (quimico == null) {
            throw new DatosInvalidosException("La receta la valida un Químico");
        }
        if (nombreMedico == null || nombreMedico.isBlank()
                || nroColegiaturaMedico == null || nroColegiaturaMedico.isBlank()) {
            throw new DatosInvalidosException("Faltan el nombre o la colegiatura del médico");
        }
        if (fechaEmision == null || fechaEmision.isAfter(LocalDate.now())) {
            throw new DatosInvalidosException("La fecha de la receta no es válida");
        }
        return new Receta(0, nombreMedico.trim(), nroColegiaturaMedico.trim(),
                fechaEmision, firmaSello, cliente, quimico);
    }

    public void agregarMedicamento(Receta receta, Medicamento medicamento,
                                   int cantidad, String indicaciones) {
        if (cantidad <= 0) {
            throw new DatosInvalidosException("La cantidad debe ser mayor a cero");
        }
        for (DetalleReceta d : receta.getDetalles()) {
            if (d.getMedicamento().getIdMedicamento() == medicamento.getIdMedicamento()) {
                throw new DatosInvalidosException("Ese medicamento ya está en la receta");
            }
        }
        String texto = (indicaciones == null || indicaciones.isBlank()) ? null : indicaciones.trim();
        receta.agregarDetalle(new DetalleReceta(0, cantidad, texto, medicamento));
    }

    public void guardar(Receta receta) {
        if (receta.getDetalles().isEmpty()) {
            throw new DatosInvalidosException("La receta no tiene medicamentos");
        }
        if (!receta.isFirmaSello()) {
            throw new RecetaRequeridaException("La receta debe tener firma y sello del médico");
        }
        recetaRepository.guardar(receta);
    }

    public Receta buscarPorId(int id) {
        return recetaRepository.buscarPorId(id);
    }
}