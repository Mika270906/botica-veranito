package botica.service;

import botica.exception.DatosInvalidosException;
import botica.exception.VendedorNoAutorizadoException;
import botica.model.contrato.IVendedor;
import botica.model.persona.Quimico;
import botica.model.receta.RecetaRetenida;
import botica.repository.RecetaConsultaRepository;
import botica.util.Auditoria;
import java.time.LocalDate;
import java.util.List;

public class RecetaConsultaService {

    private final RecetaConsultaRepository recetaConsultaRepository;

    public RecetaConsultaService(RecetaConsultaRepository recetaConsultaRepository) {
        this.recetaConsultaRepository = recetaConsultaRepository;
    }

    // CU06: consultar recetas retenidas por DNI, numero de receta o fecha
    public List<RecetaRetenida> consultar(IVendedor consultor, String dni, Integer idReceta, LocalDate fecha) {
        if (!(consultor instanceof Quimico)) {
            throw new VendedorNoAutorizadoException("Solo un Quimico Farmaceutico puede consultar recetas retenidas");
        }
        String documento = (dni == null || dni.isBlank()) ? null : dni.trim();
        if (documento == null && idReceta == null && fecha == null) {
            throw new DatosInvalidosException("Ingresa un DNI, un numero de receta o una fecha");
        }
        Auditoria.registrar("empleado " + consultor.getId(), "CONSULTA RECETA RETENIDA",
                "dni=" + documento + ", receta=" + idReceta + ", fecha=" + fecha);
        return recetaConsultaRepository.buscar(documento, idReceta, fecha);
    }

    /** Todas las recetas con controlados, de la más nueva a la más antigua. */
    public List<RecetaRetenida> listarTodas(IVendedor consultor) {
        if (!(consultor instanceof Quimico)) {
            throw new VendedorNoAutorizadoException("Solo un Quimico Farmaceutico puede consultar recetas retenidas");
        }
        return recetaConsultaRepository.buscar(null, null, null);
    }

    /** Medicamentos y venta de una receta (para el detalle). */
    public String[] detalle(IVendedor consultor, int idReceta) {
        if (!(consultor instanceof Quimico)) {
            throw new VendedorNoAutorizadoException("Solo un Quimico Farmaceutico puede consultar recetas retenidas");
        }
        Auditoria.registrar("empleado " + consultor.getId(), "CONSULTA RECETA RETENIDA", "receta=" + idReceta);
        int venta = recetaConsultaRepository.ventaDeReceta(idReceta);
        return new String[]{recetaConsultaRepository.medicamentosDeReceta(idReceta),
            venta == 0 ? "-" : String.format("V-%06d", venta)};
    }

    // Overload: solo por DNI
    public List<RecetaRetenida> consultar(IVendedor consultor, String dni) {
        return consultar(consultor, dni, null, null);
    }
}
