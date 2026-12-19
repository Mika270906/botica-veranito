package botica.service;

import botica.exception.DatosInvalidosException;
import botica.exception.RecetaRequeridaException;
import botica.exception.StockInsuficienteException;
import botica.exception.VendedorNoAutorizadoException;
import botica.model.catalogo.DetalleMedicamento;
import botica.model.catalogo.Medicamento;
import botica.model.contrato.IVendedor;
import botica.model.persona.Cliente;
import botica.model.persona.Quimico;
import botica.model.receta.DetalleReceta;
import botica.model.receta.Receta;
import botica.model.venta.Boleta;
import botica.model.venta.Comprobante;
import botica.model.venta.DetalleBoleta;
import botica.model.venta.DetalleFactura;
import botica.model.venta.DetalleVenta;
import botica.model.venta.Factura;
import botica.model.venta.MetodoPago;
import botica.model.venta.MotivoAnulacion;
import botica.model.venta.Pago;
import botica.model.venta.Venta;
import botica.repository.LoteRepository;
import botica.repository.RecetaConsultaRepository;
import botica.repository.VentaRepository;
import botica.tipo.EstadoPago;
import botica.tipo.EstadoVenta;
import botica.util.Auditoria;
import botica.util.Configuracion;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

public class VentaService {
    // CAMBIA este numero por el que diga tu documento o el profesor
    private static final int DIAS_VIGENCIA_RECETA = 90;

    private final VentaRepository ventaRepository;
    private final LoteRepository loteRepository;
    private final EmpleadoService empleadoService;
    private final CajaService cajaService;
    private final RecetaConsultaRepository recetaConsultaRepository;

    public VentaService(VentaRepository ventaRepository, LoteRepository loteRepository,
                        EmpleadoService empleadoService, CajaService cajaService,
                        RecetaConsultaRepository recetaConsultaRepository) {
        this.ventaRepository = ventaRepository;
        this.loteRepository = loteRepository;
        this.empleadoService = empleadoService;
        this.cajaService = cajaService;
        this.recetaConsultaRepository = recetaConsultaRepository;
    }

    // ------------------------------------------------------------
    // 1. Empezar la venta (la receta, si hay, ya debe estar guardada)
    // ------------------------------------------------------------
    public Venta iniciarVenta(IVendedor vendedor, Cliente cliente, Receta receta) {
        if (vendedor == null) {
            throw new DatosInvalidosException("Falta el vendedor");
        }
        if (cajaService.buscarCajaAbierta(vendedor) == null) {
            throw new VendedorNoAutorizadoException("Abre tu caja antes de vender");
        }
        Cliente clienteVenta = cliente;
        if (receta != null) {
            if (cliente != null && cliente.getId() != receta.getCliente().getId()) {
                throw new DatosInvalidosException("El cliente no coincide con el de la receta");
            }
            if (recetaConsultaRepository.contarVentasValidadas(receta.getIdReceta()) > 0) {
                throw new DatosInvalidosException("Esa receta ya fue usada en otra venta");
            }
            clienteVenta = receta.getCliente();
        }
        return new Venta(0, LocalDateTime.now(), vendedor, clienteVenta, receta);
    }

    // Venta derivada que el Químico ya autorizó: la cobra quien la derivó, con la receta retenida
    public Venta iniciarVentaDerivada(IVendedor vendedor, int idDerivada, Receta receta) {
        if (receta == null || receta.getQuimico() == null) {
            throw new DatosInvalidosException("El Químico todavía no validó la receta de esta venta");
        }
        Venta venta = iniciarVenta(vendedor, receta.getCliente(), receta);
        venta.setQuimicoAutoriza(receta.getQuimico());
        venta.setIdDerivada(idDerivada);
        return venta;
    }

    // ------------------------------------------------------------
    // 2. Agregar un medicamento (aquí se revisan las reglas)
    // ------------------------------------------------------------
    public void agregarProducto(Venta venta, Medicamento medicamento, int cantidad) {
        exigirPendiente(venta);
        if (cantidad <= 0) {
            throw new DatosInvalidosException("La cantidad debe ser mayor a cero");
        }
        // Un controlado lo vende el Químico, o quien lo derivó cuando el Químico ya validó la receta
        boolean autorizadoPorQuimico = medicamento.isControlado() && venta.getQuimicoAutoriza() != null
                && venta.getReceta() != null;
        if (!autorizadoPorQuimico && !venta.getVendedor().puedeVender(medicamento.isControlado())) {
            throw new VendedorNoAutorizadoException(
                    "Solo un Químico puede vender " + medicamento.describir());
        }
        if (medicamento.isControlado() && venta.getCliente() == null) {
            throw new DatosInvalidosException("Un medicamento controlado necesita un cliente registrado");
        }
        if (medicamento.exigeReceta()) {
            validarReceta(venta, medicamento, cantidad);
        }

        // Los lotes que ya están en esta venta se reutilizan, para no contar el stock dos veces
        List<DetalleMedicamento> lotes = obtenerLotes(venta, medicamento);
        int disponible = 0;
        for (DetalleMedicamento lote : lotes) {
            disponible += lote.getStockActual();
        }
        if (disponible < cantidad) {
            throw new StockInsuficienteException("Solo quedan " + disponible
                    + " unidades de " + medicamento.describir());
        }

        // FEFO: se saca primero del lote que vence antes
        int restante = cantidad;
        for (DetalleMedicamento lote : lotes) {
            if (restante == 0) {
                break;
            }
            int tomar = Math.min(restante, lote.getStockActual());
            if (tomar == 0) {
                continue;
            }
            lote.descontarStock(tomar);
            DetalleVenta existente = buscarDetalleDeLote(venta, lote.getIdDetalleMedicamento());
            if (existente != null) {
                existente.setCantidad(existente.getCantidad() + tomar);
                venta.setTotal(venta.calcularTotal());
            } else {
                venta.agregarDetalle(new DetalleVenta(0, tomar, medicamento.getPrecio(), lote));
            }
            restante -= tomar;
        }
    }

    private void validarReceta(Venta venta, Medicamento medicamento, int cantidad) {
        Receta receta = venta.getReceta();
        if (receta == null) {
            throw new RecetaRequeridaException(medicamento.describir() + " requiere receta");
        }
        long dias = ChronoUnit.DAYS.between(receta.getFechaEmision(), LocalDate.now());
        if (dias > DIAS_VIGENCIA_RECETA) {
            throw new RecetaRequeridaException("La receta venció hace " + (dias - DIAS_VIGENCIA_RECETA) + " dias");
        }
        int recetado = 0;
        for (DetalleReceta d : receta.getDetalles()) {
            if (d.getMedicamento().getIdMedicamento() == medicamento.getIdMedicamento()) {
                recetado += d.getCantidad();
            }
        }
        if (recetado == 0) {
            throw new RecetaRequeridaException("La receta no incluye " + medicamento.describir());
        }
        if (cantidadAgregada(venta, medicamento) + cantidad > recetado) {
            throw new RecetaRequeridaException("La receta solo autoriza " + recetado
                    + " unidades de " + medicamento.describir());
        }
    }

    private int cantidadAgregada(Venta venta, Medicamento medicamento) {
        int suma = 0;
        for (DetalleVenta d : venta.getDetalles()) {
            if (d.getMedicamento().getIdMedicamento() == medicamento.getIdMedicamento()) {
                suma += d.getCantidad();
            }
        }
        return suma;
    }

    private List<DetalleMedicamento> obtenerLotes(Venta venta, Medicamento medicamento) {
        List<DetalleMedicamento> resultado = new ArrayList<>();
        List<DetalleMedicamento> lotesBd = loteRepository.listarDisponibles(
                medicamento.getIdMedicamento(), LocalDate.now());
        for (DetalleMedicamento lote : lotesBd) {
            DetalleVenta usado = buscarDetalleDeLote(venta, lote.getIdDetalleMedicamento());
            resultado.add(usado != null ? usado.getLote() : lote);
        }
        return resultado;
    }

    private DetalleVenta buscarDetalleDeLote(Venta venta, int idLote) {
        for (DetalleVenta d : venta.getDetalles()) {
            if (d.getLote().getIdDetalleMedicamento() == idLote) {
                return d;
            }
        }
        return null;
    }
    
        // Relevo: un Técnico atiende y, cuando hay un controlado, el Químico toma la venta con su usuario y clave
    public void pasarVentaAQuimico(Venta venta, String usuarioQuimico, String claveQuimico) {
        exigirPendiente(venta);
        Quimico quimico = empleadoService.autorizarQuimico(usuarioQuimico, claveQuimico);
        if (cajaService.buscarCajaAbierta(quimico) == null) {
            throw new VendedorNoAutorizadoException("El Químico debe tener su caja abierta para tomar la venta");
        }
        IVendedor anterior = venta.getVendedor();
        venta.setVendedor(quimico);
        Auditoria.registrar("empleado " + quimico.getId(), "RELEVO DE VENTA",
                "El Químico tomó la venta que atendía el empleado " + anterior.getId());
    }

    // ------------------------------------------------------------
    // 3. Cobrar: cada llamada es un intento de pago
    //    "aprobado" es lo que respondió el POS o el cajero
    // ------------------------------------------------------------
    public Pago cobrar(Venta venta, MetodoPago metodoPago, String referenciaPos, boolean aprobado) {
        exigirPendiente(venta);
        if (venta.getDetalles().isEmpty()) {
            throw new DatosInvalidosException("Agrega al menos un producto antes de cobrar");
        }
        if (metodoPago == null) {
            throw new DatosInvalidosException("Elige el método de pago");
        }
        if (venta.exigeReceta() && venta.getReceta() == null) {
            throw new RecetaRequeridaException("La venta incluye medicamentos que requieren receta");
        }
        if (venta.contieneControlado() && venta.getCliente() == null) {
            throw new DatosInvalidosException("Un medicamento controlado necesita un cliente registrado");
        }

        String referencia = (referenciaPos == null || referenciaPos.isBlank()) ? null : referenciaPos.trim();
        Pago pago = new Pago(0, venta.getTotal(),
                aprobado ? EstadoPago.APROBADO : EstadoPago.RECHAZADO,
                referencia, LocalDateTime.now(), metodoPago);
        venta.agregarPago(pago);

        if (aprobado) {
            venta.setEstado(EstadoVenta.VALIDADA);
            venta.setComprobante(crearComprobante(venta));
            ventaRepository.guardar(venta);
        } else if (venta.contarPagosRechazados() >= Configuracion.MAX_INTENTOS_PAGO) {
            devolverStock(venta);
            venta.setEstado(EstadoVenta.RECHAZADA);
            ventaRepository.guardar(venta);
        }
        return pago;
    }

    // Factura solo si el cliente tiene RUC. Para los demás, boleta
    private Comprobante crearComprobante(Venta venta) {
        LocalDateTime ahora = LocalDateTime.now();
        boolean esFactura = venta.getCliente() != null && venta.getCliente().tieneRuc();
        if (esFactura) {
            int numero = ventaRepository.siguienteNumeroFactura(Configuracion.SERIE_FACTURA);
            Factura factura = new Factura(0, Configuracion.SERIE_FACTURA, numero,
                    ahora, venta.getTotal(), false);
            for (DetalleVenta d : venta.getDetalles()) {
                factura.agregarDetalle(new DetalleFactura(0, descripcion(d),
                        d.getCantidad(), d.getPrecioUnitario()));
            }
            return factura;
        }
        int numero = ventaRepository.siguienteNumeroBoleta(Configuracion.SERIE_BOLETA);
        Boleta boleta = new Boleta(0, Configuracion.SERIE_BOLETA, numero,
                ahora, venta.getTotal(), false);
        for (DetalleVenta d : venta.getDetalles()) {
            boleta.agregarDetalle(new DetalleBoleta(0, descripcion(d),
                    d.getCantidad(), d.getPrecioUnitario()));
        }
        return boleta;
    }

    private String descripcion(DetalleVenta d) {
        Medicamento m = d.getMedicamento();
        return m.getNombre() + " " + m.getConcentracion() + " - Lote: " + d.getLote().getNroLote();
    }

    // ------------------------------------------------------------
    // 4. Abandonar: el cliente se fue sin pagar
    // ------------------------------------------------------------
    public void abandonar(Venta venta) {
        exigirPendiente(venta);
        devolverStock(venta);
        venta.setEstado(EstadoVenta.ABANDONADA);
        if (!venta.getDetalles().isEmpty()) {
            ventaRepository.guardar(venta);
        }
    }

    // En una venta pendiente el stock se descuenta en memoria; si no se cobra, vuelve
    private void devolverStock(Venta venta) {
        for (DetalleVenta d : venta.getDetalles()) {
            d.getLote().reponerStock(d.getCantidad());
        }
    }

    // ------------------------------------------------------------
    // 5. Anular una venta ya validada (autoriza un Químico o el Administrador con su PIN)
    // ------------------------------------------------------------
    public java.util.List<IVendedor> listarAutorizadores() {
        return empleadoService.listarAutorizadores();
    }

    public Venta anularVenta(int idVenta, IVendedor solicitante, int idAutorizador,
                             String pin, MotivoAnulacion motivo) {
        Venta venta = ventaRepository.buscarPorId(idVenta);
        if (venta == null) {
            throw new DatosInvalidosException("No existe la venta " + idVenta);
        }
        // Una venta solo se anula el mismo día; después ya no (evita cambiar una caja cerrada)
        if (venta.getFecha() != null && !venta.getFecha().toLocalDate().equals(LocalDate.now())) {
            throw new DatosInvalidosException("Solo se puede anular el mismo día de la venta.");
        }
        IVendedor autorizador = empleadoService.autorizarAnulacion(idAutorizador, pin);
        venta.anular(solicitante, autorizador, motivo, LocalDateTime.now());
        ventaRepository.anular(venta);
        if (solicitante.getId() == autorizador.getId()) {
            Auditoria.registrar("empleado " + solicitante.getId(), "AUTOANULACION",
                    "Venta " + idVenta + " anulada y autorizada por la misma persona");
        }
        if (venta.contieneControlado()) {
            Auditoria.registrar("empleado " + solicitante.getId(), "ANULACION CONTROLADO",
                    "Venta " + idVenta + " anulada. AVISO PARA EL QUIMICO FARMACEUTICO");
        }
        return venta;
    }

    // ------------------------------------------------------------
    // 6. Corregir una venta: se anula la original y se abre una nueva
    // ------------------------------------------------------------
    public Venta corregirVenta(int idVenta, IVendedor solicitante, int idAutorizador,
                               String pin, MotivoAnulacion motivo, boolean copiarProductos) {
        Venta original = anularVenta(idVenta, solicitante, idAutorizador, pin, motivo);
        Venta nueva = iniciarVenta(solicitante, original.getCliente(), original.getReceta());
        if (copiarProductos) {
            for (DetalleVenta d : original.getDetalles()) {
                agregarProducto(nueva, d.getMedicamento(), d.getCantidad());
            }
        }
        Auditoria.registrar("empleado " + solicitante.getId(), "CORRECCION DE VENTA",
                "Venta " + idVenta + " anulada y reabierta");
        return nueva;
    }

    // Overload: por defecto copia los productos de la venta original
    public Venta corregirVenta(int idVenta, IVendedor solicitante, int idAutorizador,
                               String pin, MotivoAnulacion motivo) {
        return corregirVenta(idVenta, solicitante, idAutorizador, pin, motivo, true);
    }

    public java.util.List<botica.model.reporte.VentaResumen> listarResumen() {
        return ventaRepository.listarResumen();
    }

    public int siguienteIdVenta() {
        return ventaRepository.siguienteIdVenta();
    }

    public Venta buscarVenta(int idVenta) {
        return ventaRepository.buscarPorId(idVenta);
    }

    private void exigirPendiente(Venta venta) {
        if (venta.getEstado() != EstadoVenta.PENDIENTE) {
            throw new DatosInvalidosException("Esta venta ya no se puede modificar");
        }
    }
}