package botica.controller;

import botica.model.catalogo.TipoDocumento;
import botica.model.reporte.ClientePuntos;
import botica.model.persona.Cliente;
import botica.service.ClienteService;
import java.util.List;

public class ClienteController {
    private final ClienteService clienteService;

    public ClienteController(ClienteService clienteService) {
        this.clienteService = clienteService;
    }

    public List<TipoDocumento> listarTiposDocumento() {
        return clienteService.listarTiposDocumento();
    }

    public Cliente buscar(TipoDocumento tipo, String nroDocumento) {
        return clienteService.buscarPorDocumento(tipo, nroDocumento);
    }

    // Overload: registro corto
    public Cliente registrar(TipoDocumento tipo, String nroDocumento, String nombre, String apellido) {
        return clienteService.registrar(tipo, nroDocumento, nombre, apellido);
    }

    public Cliente registrar(TipoDocumento tipo, String nroDocumento, String nombre,
                             String apellido, String telefono, String direccion) {
        return clienteService.registrar(tipo, nroDocumento, nombre, apellido, telefono, direccion);
    }

    public List<ClientePuntos> listarConPuntos(String texto) {
        return clienteService.listarConPuntos(texto);
    }

    public Cliente actualizar(Cliente cliente, String nroDocumento, String nombre, String apellido, String telefono) {
        return clienteService.actualizar(cliente, nroDocumento, nombre, apellido, telefono);
    }
}
