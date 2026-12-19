package botica.service;

import botica.exception.DatosInvalidosException;
import botica.exception.VendedorNoAutorizadoException;
import botica.model.catalogo.LoteResumen;
import botica.model.catalogo.ProductoBasico;
import botica.model.contrato.IVendedor;
import botica.model.persona.Quimico;
import botica.repository.InventarioRepository;
import botica.tipo.DestinoFinal;
import botica.tipo.MotivoBaja;
import botica.util.Auditoria;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class InventarioService {

    private final InventarioRepository inventarioRepository;

    public InventarioService(InventarioRepository inventarioRepository) {
        this.inventarioRepository = inventarioRepository;
    }

    public List<LoteResumen> listarLotesConStock() {
        return inventarioRepository.listarLotesConStock();
    }

    public List<LoteResumen> listarLotesPorVencer(int dias) {
        return inventarioRepository.listarLotesPorVencer(dias);
    }

    public List<InventarioRepository.LoteCuarentena> listarEnCuarentena() {
        return inventarioRepository.listarEnCuarentena();
    }

    public List<String[]> ultimasBajas(int limite) {
        return inventarioRepository.ultimasBajas(limite);
    }

    public List<LoteResumen> listarLotes(int idMedicamento) {
        return inventarioRepository.listarLotes(idMedicamento);
    }

    // ---------- CU07: dar de baja medicamentos vencidos o deteriorados ----------
    public void darDeBaja(IVendedor responsable, int idLote, int cantidad, MotivoBaja motivo) {
        exigirQuimico(responsable);
        if (cantidad <= 0) {
            throw new DatosInvalidosException("La cantidad debe ser mayor a cero");
        }
        if (motivo == null) {
            throw new DatosInvalidosException("Elige el motivo de la baja");
        }
        LoteResumen lote = inventarioRepository.buscarLote(idLote);
        if (lote == null) {
            throw new DatosInvalidosException("No existe el lote");
        }
        if (motivo == MotivoBaja.VENCIDO && !lote.estaVencido()) {
            throw new DatosInvalidosException("Ese lote todavia no esta vencido");
        }
        if (!inventarioRepository.enviarACuarentena(idLote, cantidad, responsable.getId())) {
            throw new DatosInvalidosException("La cantidad supera el stock del lote");
        }
        Auditoria.registrar(usuario(responsable), "BAJA A CUARENTENA",
                lote.getMedicamento() + " lote " + lote.getNroLote() + ", " + cantidad
                + " unidades, motivo: " + motivo.getEtiqueta());
    }

    public void registrarDestinoFinal(IVendedor responsable, int idLote, int cantidad, DestinoFinal destino) {
        exigirQuimico(responsable);
        if (cantidad <= 0) {
            throw new DatosInvalidosException("La cantidad debe ser mayor a cero");
        }
        if (destino == null) {
            throw new DatosInvalidosException("Elige el destino final");
        }
        LoteResumen lote = inventarioRepository.buscarLote(idLote);
        if (lote == null) {
            throw new DatosInvalidosException("No existe el lote");
        }
        if (!inventarioRepository.registrarDestinoFinal(idLote, cantidad)) {
            throw new DatosInvalidosException("La cantidad supera las unidades en cuarentena del lote");
        }
        Auditoria.registrar(usuario(responsable), "DESTINO FINAL",
                lote.getMedicamento() + " lote " + lote.getNroLote() + ", " + cantidad
                + " unidades, destino: " + destino.getEtiqueta());
    }

    // ---------- CU08: recepcion de mercaderia ----------
    // Devuelve null si el codigo no esta registrado (la vista ofrece registrar el producto nuevo)
    public ProductoBasico buscarPorCodigo(String codigoBarras) {
        if (codigoBarras == null || codigoBarras.isBlank()) {
            throw new DatosInvalidosException("Escanea o escribe el codigo de barras");
        }
        return inventarioRepository.buscarProductoPorCodigo(codigoBarras.trim());
    }

    public Map<Integer, String> listarCategorias() {
        return inventarioRepository.listarCategorias();
    }

    public int registrarProductoNuevo(IVendedor responsable, ProductoBasico p) {
        exigirQuimico(responsable);
        if (p.getCodigoBarras() == null || p.getCodigoBarras().isBlank()
                || p.getCodigoBarras().trim().length() > 13) {
            throw new DatosInvalidosException("El codigo de barras debe tener entre 1 y 13 caracteres");
        }
        if (inventarioRepository.buscarProductoPorCodigo(p.getCodigoBarras().trim()) != null) {
            throw new DatosInvalidosException("Ese codigo de barras ya esta registrado");
        }
        if (esVacio(p.getNombre()) || esVacio(p.getPresentacion())
                || esVacio(p.getConcentracion()) || esVacio(p.getPrincipioActivo())) {
            throw new DatosInvalidosException("Completa nombre, presentacion, concentracion y principio activo");
        }
        if (p.getPrecio() < 0 || p.getStockMinimo() < 0) {
            throw new DatosInvalidosException("El precio y el stock minimo no pueden ser negativos");
        }
        if (p.getIdCategoria() <= 0) {
            throw new DatosInvalidosException("Elige una categoria");
        }
        p.setCodigoBarras(p.getCodigoBarras().trim());
        int id = inventarioRepository.crearProducto(p);
        Auditoria.registrar(usuario(responsable), "PRODUCTO NUEVO", p.getNombre() + " " + p.getConcentracion());
        return id;
    }

    public void recibirLote(IVendedor responsable, int idMedicamento, String nroLote,
                            LocalDate vencimiento, int cantidad) {
        exigirQuimico(responsable);
        if (nroLote == null || nroLote.isBlank()) {
            throw new DatosInvalidosException("Ingresa el numero de lote");
        }
        if (cantidad <= 0) {
            throw new DatosInvalidosException("La cantidad debe ser mayor a cero");
        }
        if (vencimiento == null || !vencimiento.isAfter(LocalDate.now())) {
            throw new DatosInvalidosException("La fecha de vencimiento debe ser futura");
        }
        String lote = nroLote.trim();
        LoteResumen existente = inventarioRepository.buscarLote(idMedicamento, lote);
        if (existente != null) {
            if (!existente.getFechaVencimiento().equals(vencimiento)) {
                throw new DatosInvalidosException("Ese lote ya existe con otra fecha de vencimiento");
            }
            inventarioRepository.sumarStock(existente.getIdLote(), cantidad, responsable.getId());
        } else {
            inventarioRepository.crearLote(idMedicamento, lote, vencimiento, cantidad, responsable.getId());
        }
        Auditoria.registrar(usuario(responsable), "RECEPCION",
                "medicamento " + idMedicamento + " lote " + lote + ", " + cantidad + " unidades");
    }

    private void exigirQuimico(IVendedor responsable) {
        if (!(responsable instanceof Quimico)) {
            throw new VendedorNoAutorizadoException("Solo un Quimico Farmaceutico puede hacer esta operacion");
        }
    }

    private boolean esVacio(String texto) {
        return texto == null || texto.isBlank();
    }

    private String usuario(IVendedor responsable) {
        return "empleado " + responsable.getId();
    }
}