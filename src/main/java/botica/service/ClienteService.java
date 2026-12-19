package botica.service;

import botica.exception.DatosInvalidosException;
import botica.model.catalogo.TipoDocumento;
import botica.model.reporte.ClientePuntos;
import botica.model.persona.Cliente;
import botica.repository.ClienteRepository;
import botica.repository.TipoDocumentoRepository;
import botica.util.ReglaDocumento;
import java.util.List;

public class ClienteService {
    private final ClienteRepository clienteRepository;
    private final TipoDocumentoRepository tipoDocumentoRepository;

    public ClienteService(ClienteRepository clienteRepository,
                          TipoDocumentoRepository tipoDocumentoRepository) {
        this.clienteRepository = clienteRepository;
        this.tipoDocumentoRepository = tipoDocumentoRepository;
    }

    public List<TipoDocumento> listarTiposDocumento() {
        return tipoDocumentoRepository.listar();
    }

    public Cliente buscarPorDocumento(TipoDocumento tipo, String nroDocumento) {
        validarDocumento(tipo, nroDocumento);
        return clienteRepository.buscarPorDocumento(tipo.getIdTipoDocumento(), numero(tipo, nroDocumento));
    }

    // Overload: registro corto, sin teléfono ni dirección
    public Cliente registrar(TipoDocumento tipo, String nroDocumento, String nombre, String apellido) {
        return registrar(tipo, nroDocumento, nombre, apellido, null, null);
    }

    public Cliente registrar(TipoDocumento tipo, String nroDocumento, String nombre,
                             String apellido, String telefono, String direccion) {
        validarDocumento(tipo, nroDocumento);
        if (nombre == null || nombre.isBlank()) {
            throw new DatosInvalidosException("Falta el nombre del cliente");
        }
        boolean esRuc = "ruc".equalsIgnoreCase(tipo.getNombre());
        if (!esRuc && (apellido == null || apellido.isBlank())) {
            throw new DatosInvalidosException("Falta el apellido del cliente");
        }
        if (!esRuc) {
            validarSoloLetras(nombre, apellido);
        }
        if (clienteRepository.buscarPorDocumento(tipo.getIdTipoDocumento(), numero(tipo, nroDocumento)) != null) {
            throw new DatosInvalidosException("Ya existe un cliente con ese documento");
        }
        Cliente cliente = new Cliente(0, nombre.trim(), vacioANull(apellido), tipo,
                numero(tipo, nroDocumento), vacioANull(telefono), vacioANull(direccion));
        clienteRepository.guardar(cliente);
        return cliente;
    }

    private void validarSoloLetras(String nombre, String apellido) {
        if (!ReglaDocumento.SOLO_LETRAS.matcher(nombre.trim()).matches()) {
            throw new DatosInvalidosException("El nombre solo puede tener letras.");
        }
        if (!ReglaDocumento.SOLO_LETRAS.matcher(apellido.trim()).matches()) {
            throw new DatosInvalidosException("El apellido solo puede tener letras.");
        }
    }

    private void validarDocumento(TipoDocumento tipo, String nroDocumento) {
        if (tipo == null) {
            throw new DatosInvalidosException("Elige el tipo de documento");
        }
        ReglaDocumento regla = ReglaDocumento.de(tipo.getNombre());
        if (!regla.esValido(nroDocumento)) {
            throw new DatosInvalidosException(regla.mensajeFormato());
        }
    }

    // Número listo para guardar o buscar (sin espacios y en mayúsculas)
    private String numero(TipoDocumento tipo, String nroDocumento) {
        return ReglaDocumento.de(tipo.getNombre()).normalizar(nroDocumento);
    }

    private String vacioANull(String texto) {
        return (texto == null || texto.isBlank()) ? null : texto.trim();
    }

    public List<ClientePuntos> listarConPuntos(String texto) {
        return clienteRepository.listarConPuntos(texto);
    }

    // Editar Datos (Ficha de Cliente)
    public Cliente actualizar(Cliente cliente, String nroDocumento, String nombre, String apellido, String telefono) {
        validarDocumento(cliente.getTipoDocumento(), nroDocumento);
        if (nombre == null || nombre.isBlank()) {
            throw new DatosInvalidosException("Falta el nombre del cliente");
        }
        Cliente otro = clienteRepository.buscarPorDocumento(cliente.getTipoDocumento().getIdTipoDocumento(), numero(cliente.getTipoDocumento(), nroDocumento));
        if (otro != null && otro.getId() != cliente.getId()) {
            throw new DatosInvalidosException("Ya existe un cliente con ese documento");
        }
        cliente.setNroDocumento(numero(cliente.getTipoDocumento(), nroDocumento));
        cliente.setNombre(nombre.trim());
        cliente.setApellido(apellido == null ? null : apellido.trim());
        cliente.setTelefono(telefono == null || telefono.isBlank() ? null : telefono.trim());
        clienteRepository.actualizar(cliente);
        return cliente;
    }
}
