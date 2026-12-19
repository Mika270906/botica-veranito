package botica.controller;

import botica.model.catalogo.Categoria;
import botica.model.catalogo.DetalleMedicamento;
import botica.model.catalogo.ItemCatalogo;
import botica.model.catalogo.Medicamento;
import botica.model.venta.MetodoPago;
import botica.model.venta.MotivoAnulacion;
import botica.service.CatalogoService;
import java.util.List;

public class CatalogoController {
    private final CatalogoService catalogoService;

    public CatalogoController(CatalogoService catalogoService) {
        this.catalogoService = catalogoService;
    }

    public List<Medicamento> buscarMedicamentos(String texto) {
        return catalogoService.buscarMedicamentos(texto);
    }

    public List<DetalleMedicamento> lotesDisponibles(Medicamento medicamento) {
        return catalogoService.lotesDisponibles(medicamento);
    }

    public List<MetodoPago> listarMetodosPago() {
        return catalogoService.listarMetodosPago();
    }

    public List<MotivoAnulacion> listarMotivosAnulacion() {
        return catalogoService.listarMotivosAnulacion();
    }

    public List<ItemCatalogo> listarCatalogo(String texto, int idCategoria) {
        return catalogoService.listarCatalogo(texto, idCategoria);
    }

    public List<Categoria> listarCategorias() {
        return catalogoService.listarCategorias();
    }
}
