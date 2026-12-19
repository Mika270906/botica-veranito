package botica.controller;

import botica.exception.DatosInvalidosException;
import botica.exception.VendedorNoAutorizadoException;
import botica.model.catalogo.Medicamento;
import botica.model.persona.Cliente;
import botica.model.receta.Receta;
import botica.model.venta.MetodoPago;
import botica.model.venta.MotivoAnulacion;
import botica.model.venta.Pago;
import botica.model.venta.Venta;
import botica.service.VentaService;
import botica.tipo.EstadoVenta;

public class VentaController {
    private final VentaService ventaService;
    private final SesionController sesionController;
    private Venta ventaActual;       // la venta que se está atendiendo

    public VentaController(VentaService ventaService, SesionController sesionController) {
        this.ventaService = ventaService;
        this.sesionController = sesionController;
    }

    public Venta nuevaVenta(Cliente cliente, Receta receta) {
        if (!sesionController.haySesion()) {
            throw new VendedorNoAutorizadoException("Inicia sesión antes de vender");
        }
        ventaActual = ventaService.iniciarVenta(sesionController.getUsuarioActual(), cliente, receta);
        return ventaActual;
    }

    // Overload: venta rápida, sin cliente ni receta
    public Venta nuevaVenta() {
        return nuevaVenta(null, null);
    }

    // Venta derivada al Químico que ya tiene la receta validada
    public Venta nuevaVentaDerivada(int idDerivada, Receta receta) {
        if (!sesionController.haySesion()) {
            throw new VendedorNoAutorizadoException("Inicia sesión antes de vender");
        }
        ventaActual = ventaService.iniciarVentaDerivada(sesionController.getUsuarioActual(), idDerivada, receta);
        return ventaActual;
    }

    public void agregarProducto(Medicamento medicamento, int cantidad) {
        exigirVenta();
        ventaService.agregarProducto(ventaActual, medicamento, cantidad);
    }
        // El Químico toma la venta en curso con su usuario y clave
    public void pasarAQuimico(String usuarioQuimico, String claveQuimico) {
        exigirVenta();
        ventaService.pasarVentaAQuimico(ventaActual, usuarioQuimico, claveQuimico);
    }

    public Pago cobrar(MetodoPago metodoPago, String referenciaPos, boolean aprobado) {
        exigirVenta();
        return ventaService.cobrar(ventaActual, metodoPago, referenciaPos, aprobado);
    }

    public void abandonar() {
        exigirVenta();
        ventaService.abandonar(ventaActual);
        ventaActual = null;
    }

    // true mientras la venta sigue abierta (falta cobrar o reintentar el pago)
    public boolean hayVentaEnCurso() {
        return ventaActual != null && ventaActual.getEstado() == EstadoVenta.PENDIENTE;
    }

    public Venta getVentaActual() {
        return ventaActual;
    }

    // Cuando la vista ya mostró el resultado final (validada o rechazada)
    public void terminarVenta() {
        ventaActual = null;
    }

    public java.util.List<botica.model.contrato.IVendedor> listarAutorizadores() {
        return ventaService.listarAutorizadores();
    }

    public Venta anularVenta(int idVenta, int idAutorizador, String pin, MotivoAnulacion motivo) {
        if (!sesionController.haySesion()) {
            throw new VendedorNoAutorizadoException("Inicia sesión antes de anular");
        }
        return ventaService.anularVenta(idVenta, sesionController.getUsuarioActual(),
                idAutorizador, pin, motivo);
    }

    // La venta nueva queda como venta actual, lista para cobrar
    public Venta corregirVenta(int idVenta, int idAutorizador, String pin,
                               MotivoAnulacion motivo, boolean copiarProductos) {
        if (!sesionController.haySesion()) {
            throw new VendedorNoAutorizadoException("Inicia sesión antes de corregir");
        }
        ventaActual = ventaService.corregirVenta(idVenta, sesionController.getUsuarioActual(),
                idAutorizador, pin, motivo, copiarProductos);
        return ventaActual;
    }

    public java.util.List<botica.model.reporte.VentaResumen> listarResumen() {
        return ventaService.listarResumen();
    }

    public int siguienteIdVenta() {
        return ventaService.siguienteIdVenta();
    }

    public Venta buscarVenta(int idVenta) {
        return ventaService.buscarVenta(idVenta);
    }

    private void exigirVenta() {
        if (ventaActual == null) {
            throw new DatosInvalidosException("Primero inicia una venta");
        }
    }
}