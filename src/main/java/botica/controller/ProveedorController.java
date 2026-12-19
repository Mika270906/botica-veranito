package botica.controller;

import botica.model.catalogo.Proveedor;
import botica.service.ProveedorService;
import java.util.List;

public class ProveedorController {

    private final ProveedorService proveedorService;
    private final SesionController sesionController;

    public ProveedorController(ProveedorService proveedorService, SesionController sesionController) {
        this.proveedorService = proveedorService;
        this.sesionController = sesionController;
    }

    public List<Proveedor> listarActivos() {
        return proveedorService.listarActivos();
    }

    public Proveedor registrar(String razonSocial, String ruc, String telefono, String correo, String direccion) {
        return proveedorService.registrar(sesionController.getUsuarioActual(), razonSocial, ruc, telefono, correo,
                direccion);
    }
}
