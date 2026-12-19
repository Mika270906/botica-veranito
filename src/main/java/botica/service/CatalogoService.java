package botica.service;

import botica.exception.DatosInvalidosException;
import botica.model.catalogo.Categoria;
import botica.model.catalogo.DetalleMedicamento;
import botica.model.catalogo.ItemCatalogo;
import botica.model.catalogo.Medicamento;
import botica.model.venta.MetodoPago;
import botica.model.venta.MotivoAnulacion;
import botica.repository.CategoriaRepository;
import botica.repository.LoteRepository;
import botica.repository.MedicamentoRepository;
import botica.repository.MetodoPagoRepository;
import botica.repository.MotivoAnulacionRepository;
import java.time.LocalDate;
import java.util.List;

public class CatalogoService {
    private final MedicamentoRepository medicamentoRepository;
    private final LoteRepository loteRepository;
    private final MetodoPagoRepository metodoPagoRepository;
    private final MotivoAnulacionRepository motivoAnulacionRepository;
    private final CategoriaRepository categoriaRepository = new CategoriaRepository();

    public CatalogoService(MedicamentoRepository medicamentoRepository,
                           LoteRepository loteRepository,
                           MetodoPagoRepository metodoPagoRepository,
                           MotivoAnulacionRepository motivoAnulacionRepository) {
        this.medicamentoRepository = medicamentoRepository;
        this.loteRepository = loteRepository;
        this.metodoPagoRepository = metodoPagoRepository;
        this.motivoAnulacionRepository = motivoAnulacionRepository;
    }

    public List<Medicamento> buscarMedicamentos(String texto) {
        if (texto == null || texto.trim().length() < 2) {
            throw new DatosInvalidosException("Escribe al menos 2 letras para buscar");
        }
        return medicamentoRepository.buscarPorTexto(texto.trim());
    }

    // Lotes con stock y sin vencer, el que vence primero va primero
    public List<DetalleMedicamento> lotesDisponibles(Medicamento medicamento) {
        return loteRepository.listarDisponibles(medicamento.getIdMedicamento(), LocalDate.now());
    }

    public List<MetodoPago> listarMetodosPago() {
        return metodoPagoRepository.listar();
    }

    public List<MotivoAnulacion> listarMotivosAnulacion() {
        return motivoAnulacionRepository.listar();
    }

    // Catálogo de Ventas: sin mínimo de letras (vacío = todo el catálogo)
    public List<ItemCatalogo> listarCatalogo(String texto, int idCategoria) {
        return medicamentoRepository.listarCatalogo(texto, idCategoria);
    }

    public List<Categoria> listarCategorias() {
        return categoriaRepository.listar();
    }
}
