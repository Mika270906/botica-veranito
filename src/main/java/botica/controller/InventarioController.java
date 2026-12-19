package botica.controller;

import botica.exception.VendedorNoAutorizadoException;
import botica.model.catalogo.LoteResumen;
import botica.model.catalogo.ProductoBasico;
import botica.service.InventarioService;
import botica.tipo.DestinoFinal;
import botica.tipo.MotivoBaja;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class InventarioController {

    private final InventarioService inventarioService;
    private final SesionController sesionController;

    public InventarioController(InventarioService inventarioService, SesionController sesionController) {
        this.inventarioService = inventarioService;
        this.sesionController = sesionController;
    }

    public List<LoteResumen> listarLotesConStock() {
        return inventarioService.listarLotesConStock();
    }

    public List<LoteResumen> listarLotesPorVencer(int dias) {
        return inventarioService.listarLotesPorVencer(dias);
    }

    public List<botica.repository.InventarioRepository.LoteCuarentena> listarEnCuarentena() {
        return inventarioService.listarEnCuarentena();
    }

    public List<String[]> ultimasBajas(int limite) {
        return inventarioService.ultimasBajas(limite);
    }

    public List<LoteResumen> listarLotes(int idMedicamento) {
        return inventarioService.listarLotes(idMedicamento);
    }

    public void darDeBaja(int idLote, int cantidad, MotivoBaja motivo) {
        exigirSesion();
        inventarioService.darDeBaja(sesionController.getUsuarioActual(), idLote, cantidad, motivo);
    }

    public void registrarDestinoFinal(int idLote, int cantidad, DestinoFinal destino) {
        exigirSesion();
        inventarioService.registrarDestinoFinal(sesionController.getUsuarioActual(), idLote, cantidad, destino);
    }

    public ProductoBasico buscarPorCodigo(String codigoBarras) {
        return inventarioService.buscarPorCodigo(codigoBarras);
    }

    public Map<Integer, String> listarCategorias() {
        return inventarioService.listarCategorias();
    }

    public int registrarProductoNuevo(ProductoBasico producto) {
        exigirSesion();
        return inventarioService.registrarProductoNuevo(sesionController.getUsuarioActual(), producto);
    }

    public void recibirLote(int idMedicamento, String nroLote, LocalDate vencimiento, int cantidad) {
        exigirSesion();
        inventarioService.recibirLote(sesionController.getUsuarioActual(), idMedicamento,
                nroLote, vencimiento, cantidad);
    }

    private void exigirSesion() {
        if (!sesionController.haySesion()) {
            throw new VendedorNoAutorizadoException("Inicia sesión primero");
        }
    }
}