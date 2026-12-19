package botica.service;

import botica.exception.DatosInvalidosException;
import botica.exception.StockInsuficienteException;
import botica.exception.VendedorNoAutorizadoException;
import botica.model.catalogo.DetalleMedicamento;
import botica.model.catalogo.Medicamento;
import botica.model.contrato.IVendedor;
import botica.model.persona.Cliente;
import botica.model.persona.Quimico;
import botica.model.receta.Receta;
import botica.model.reporte.QuimicoTurno;
import botica.model.reporte.VentaDerivada;
import botica.repository.ClienteRepository;
import botica.repository.DerivacionRepository;
import botica.repository.LoteRepository;
import botica.repository.MedicamentoRepository;
import botica.util.Auditoria;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Derivación de ventas de controlados: el Técnico o el Administrador no pueden venderlos, así que
 * se los pasan al Químico de turno (el que marcó su entrada hoy y aún no marcó su salida).
 * El Químico valida la receta (queda retenida) o la rechaza; si la valida, quien derivó la cobra.
 */
public class DerivacionService {

    private final DerivacionRepository derivacionRepository;
    private final LoteRepository loteRepository;
    private final MedicamentoRepository medicamentoRepository;
    private final ClienteRepository clienteRepository;
    private final RecetaService recetaService;

    public DerivacionService(DerivacionRepository derivacionRepository, LoteRepository loteRepository,
                             MedicamentoRepository medicamentoRepository, ClienteRepository clienteRepository,
                             RecetaService recetaService) {
        this.derivacionRepository = derivacionRepository;
        this.loteRepository = loteRepository;
        this.medicamentoRepository = medicamentoRepository;
        this.clienteRepository = clienteRepository;
        this.recetaService = recetaService;
    }

    public List<QuimicoTurno> quimicosEnTurno() {
        return derivacionRepository.listarQuimicosEnTurno();
    }

    public boolean hayQuimicoEnTurno() {
        return !quimicosEnTurno().isEmpty();
    }

    public boolean estaEnTurno(IVendedor quimico) {
        if (!(quimico instanceof Quimico)) {
            return false;
        }
        for (QuimicoTurno q : quimicosEnTurno()) {
            if (q.idEmpleado() == quimico.getId()) {
                return true;
            }
        }
        return false;
    }

    /** El Técnico o el Administrador deriva un controlado al Químico de turno. Devuelve el id de la venta. */
    public int derivar(IVendedor vendedor, Cliente cliente, Medicamento medicamento, int cantidad) {
        if (vendedor == null) {
            throw new VendedorNoAutorizadoException("Inicia sesión antes de derivar");
        }
        if (vendedor instanceof Quimico) {
            throw new DatosInvalidosException("El Químico vende los controlados directamente");
        }
        if (medicamento == null || !medicamento.isControlado()) {
            throw new DatosInvalidosException("Solo se derivan medicamentos controlados");
        }
        if (cliente == null) {
            throw new DatosInvalidosException("Un medicamento controlado necesita un cliente registrado");
        }
        if (cantidad <= 0) {
            throw new DatosInvalidosException("La cantidad debe ser mayor a cero");
        }
        if (!hayQuimicoEnTurno()) {
            throw new VendedorNoAutorizadoException("No hay un Químico de turno. Debe marcar su asistencia.");
        }
        List<DerivacionRepository.LineaLote> lineas = repartirEnLotes(medicamento, cantidad);
        int id = derivacionRepository.crear(vendedor.getId(), cliente.getId(), lineas);
        Auditoria.registrar("empleado " + vendedor.getId(), "VENTA DERIVADA",
                "Venta " + id + ": " + medicamento.describir() + " x" + cantidad + " derivada al Químico de turno");
        return id;
    }

    // FEFO: primero el lote que vence antes. Aquí solo se reserva el lote; el stock se descuenta al cobrar
    static List<DerivacionRepository.LineaLote> repartir(List<DetalleMedicamento> lotes, double precio,
                                                         int cantidad, String nombre) {
        int disponible = 0;
        for (DetalleMedicamento l : lotes) {
            disponible += l.getStockActual();
        }
        if (disponible < cantidad) {
            throw new StockInsuficienteException("Solo quedan " + disponible + " unidades de " + nombre);
        }
        List<DerivacionRepository.LineaLote> lineas = new ArrayList<>();
        int restante = cantidad;
        for (DetalleMedicamento l : lotes) {
            if (restante == 0) {
                break;
            }
            int tomar = Math.min(restante, l.getStockActual());
            if (tomar > 0) {
                lineas.add(new DerivacionRepository.LineaLote(l.getIdDetalleMedicamento(), tomar, precio));
                restante -= tomar;
            }
        }
        return lineas;
    }

    private List<DerivacionRepository.LineaLote> repartirEnLotes(Medicamento m, int cantidad) {
        List<DetalleMedicamento> lotes = loteRepository.listarDisponibles(m.getIdMedicamento(), LocalDate.now());
        return repartir(lotes, m.getPrecio(), cantidad, m.describir());
    }

    /** Lo que ve el Químico. Si no está de turno, no ve nada. */
    public List<VentaDerivada> listarParaQuimico(IVendedor quimico) {
        if (!estaEnTurno(quimico)) {
            return List.of();
        }
        return derivacionRepository.listarEsperandoQuimico();
    }

    /** Ventas controladas que el Químico ya autorizó y que debe cobrar en su caja. */
    public List<VentaDerivada> listarPorCobrar(IVendedor quimico) {
        if (!(quimico instanceof Quimico)) {
            return List.of();
        }
        return derivacionRepository.listarAutorizadas();
    }

    public List<VentaDerivada> listarHistorial(IVendedor quimico) {
        if (!(quimico instanceof Quimico)) {
            return List.of();
        }
        return derivacionRepository.listarHistorial();
    }

    public List<VentaDerivada> listarDeEmpleado(IVendedor vendedor) {
        if (vendedor == null) {
            return List.of();
        }
        return derivacionRepository.listarDeEmpleado(vendedor.getId());
    }

    public VentaDerivada buscar(int idVenta) {
        return derivacionRepository.buscar(idVenta);
    }

    /**
     * El Químico de turno valida la receta: se guarda la receta (queda retenida) con los
     * controlados de la venta y la venta queda autorizada para cobrarse.
     */
    public Receta autorizar(IVendedor usuario, int idVenta, String nombreMedico, String colegiaturaMedico,
                            LocalDate fechaEmision, boolean firmaSello, String indicaciones) {
        Quimico quimico = exigirQuimicoEnTurno(usuario);
        VentaDerivada v = exigirEsperando(idVenta);
        Cliente cliente = clienteRepository.buscarPorId(v.idCliente());
        if (cliente == null) {
            throw new DatosInvalidosException("La venta derivada no tiene cliente");
        }
        Receta receta = recetaService.nueva(cliente, quimico, nombreMedico, colegiaturaMedico, fechaEmision, firmaSello);
        for (VentaDerivada.Linea l : v.lineas()) {
            Medicamento m = medicamentoRepository.buscarPorId(l.idMedicamento());
            recetaService.agregarMedicamento(receta, m, l.cantidad(), indicaciones);
        }
        recetaService.guardar(receta);
        if (!derivacionRepository.autorizar(idVenta, receta.getIdReceta())) {
            throw new DatosInvalidosException("Otro Químico ya atendió esta venta");
        }
        Auditoria.registrar("empleado " + quimico.getId(), "VENTA DERIVADA AUTORIZADA",
                "Venta " + idVenta + " autorizada con la receta " + receta.getIdReceta());
        return receta;
    }

    public void rechazar(IVendedor usuario, int idVenta, String motivo) {
        Quimico quimico = exigirQuimicoEnTurno(usuario);
        exigirEsperando(idVenta);
        if (motivo == null || motivo.isBlank()) {
            throw new DatosInvalidosException("Escribe el motivo del rechazo");
        }
        if (!derivacionRepository.rechazar(idVenta)) {
            throw new DatosInvalidosException("Otro Químico ya atendió esta venta");
        }
        Auditoria.registrar("empleado " + quimico.getId(), "VENTA DERIVADA RECHAZADA",
                "Venta " + idVenta + ": " + motivo.trim());
    }

    /** Quien derivó la quita de su lista (si aún espera al Químico o si fue rechazada). */
    public void quitar(IVendedor vendedor, int idVenta) {
        VentaDerivada v = derivacionRepository.buscar(idVenta);
        if (v == null) {
            return;
        }
        if (vendedor == null || v.idEmpleado() != vendedor.getId()) {
            throw new VendedorNoAutorizadoException("Solo quien derivó la venta puede quitarla");
        }
        if (v.autorizada()) {
            throw new DatosInvalidosException("La receta ya fue validada: cobra la venta");
        }
        derivacionRepository.eliminar(idVenta);
        Auditoria.registrar("empleado " + vendedor.getId(), "VENTA DERIVADA QUITADA", "Venta " + idVenta);
    }

    /** Receta que validó el Químico (con el cliente, el Químico y los medicamentos). */
    public Receta recetaDe(VentaDerivada v) {
        if (v == null || !v.autorizada()) {
            throw new DatosInvalidosException("El Químico todavía no validó la receta de esta venta");
        }
        Receta r = recetaService.buscarPorId(v.idReceta());
        if (r == null) {
            throw new DatosInvalidosException("No se encontró la receta de la venta derivada");
        }
        return r;
    }

    /** Se llama cuando la venta derivada ya se cobró (quedó guardada como una venta nueva). */
    public void cerrar(int idVenta) {
        derivacionRepository.eliminar(idVenta);
    }

    private Quimico exigirQuimicoEnTurno(IVendedor usuario) {
        if (!(usuario instanceof Quimico quimico)) {
            throw new VendedorNoAutorizadoException("Solo el Químico atiende las ventas derivadas");
        }
        if (!estaEnTurno(quimico)) {
            throw new VendedorNoAutorizadoException("Marca tu asistencia para atender ventas derivadas");
        }
        return quimico;
    }

    private VentaDerivada exigirEsperando(int idVenta) {
        VentaDerivada v = derivacionRepository.buscar(idVenta);
        if (v == null || !v.esperandoQuimico()) {
            throw new DatosInvalidosException("Esa venta ya fue atendida");
        }
        return v;
    }
}
