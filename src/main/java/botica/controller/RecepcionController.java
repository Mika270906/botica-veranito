package botica.controller;

import botica.model.catalogo.ProductoRecepcion;
import botica.model.catalogo.Proveedor;
import botica.model.reporte.ItemRecepcion;
import botica.model.reporte.RecepcionRegistrada;
import botica.model.reporte.RecepcionResumen;
import botica.service.RecepcionService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public class RecepcionController {

    private final RecepcionService recepcionService;
    private final SesionController sesionController;

    public RecepcionController(RecepcionService recepcionService, SesionController sesionController) {
        this.recepcionService = recepcionService;
        this.sesionController = sesionController;
    }

    public List<ProductoRecepcion> buscarProductos(String texto) {
        return recepcionService.buscarProductos(texto);
    }

    public int registrar(Proveedor proveedor, String tipoComprobante, String nroComprobante, List<ItemRecepcion> items) {
        return recepcionService.registrar(sesionController.getUsuarioActual(), proveedor, tipoComprobante,
                nroComprobante, items);
    }

    public List<RecepcionRegistrada> listarRecientes() {
        return recepcionService.listarRecientes();
    }

    public List<RecepcionResumen> listarResumenesRecientes(int dias) {
        return recepcionService.listarResumenesRecientes(dias);
    }

    public int actualizarPrecios(Map<String, BigDecimal> precios) {
        return recepcionService.actualizarPrecios(sesionController.getUsuarioActual(), precios);
    }
}
