package botica.model.venta;

import botica.util.Dinero;
import botica.exception.AnulacionInvalidaException;
import botica.model.contrato.IVendedor;
import botica.model.persona.Cliente;
import botica.model.receta.Receta;
import botica.tipo.EstadoPago;
import botica.tipo.EstadoVenta;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Venta {
    private int idVenta;
    private LocalDateTime fecha;
    private double total;
    private EstadoVenta estado;
    private IVendedor vendedor;          // no es Empleado: es quien sabe vender
    private Cliente cliente;             // puede ser null
    private Receta receta;               // puede ser null
    private MotivoAnulacion motivo;      // solo si se anuló
    private IVendedor solicitante;       // quién pidió anular
    private IVendedor autorizador;       // quién autorizó la anulación (Administrador, con su PIN)
    private LocalDateTime fechaAnulacion;
    private List<DetalleVenta> detalles;
    private List<Pago> pagos;
    private Comprobante comprobante;     // Boleta o Factura
    private botica.model.persona.Quimico quimicoAutoriza;  // Químico que validó la receta de una venta derivada
    private int idDerivada;              // venta derivada (pendiente) que se está cobrando; 0 si no es derivada

    // Constructor completo (para cuando se lee de MySQL)
    public Venta(int idVenta, LocalDateTime fecha, double total, EstadoVenta estado,
                 IVendedor vendedor, Cliente cliente, Receta receta,
                 MotivoAnulacion motivo, IVendedor solicitante, IVendedor autorizador,
                 LocalDateTime fechaAnulacion) {
        this.idVenta = idVenta;
        this.fecha = fecha;
        this.total = total;
        this.estado = estado;
        this.vendedor = vendedor;
        this.cliente = cliente;
        this.receta = receta;
        this.motivo = motivo;
        this.solicitante = solicitante;
        this.autorizador = autorizador;
        this.fechaAnulacion = fechaAnulacion;
        this.detalles = new ArrayList<>();
        this.pagos = new ArrayList<>();
    }

    // Overload: constructor para una venta nueva (empieza Pendiente)
    public Venta(int idVenta, LocalDateTime fecha, IVendedor vendedor,
                 Cliente cliente, Receta receta) {
        this(idVenta, fecha, 0.0, EstadoVenta.PENDIENTE, vendedor, cliente, receta,
                null, null, null, null);
    }

    public botica.model.persona.Quimico getQuimicoAutoriza() { return quimicoAutoriza; }
    public void setQuimicoAutoriza(botica.model.persona.Quimico quimicoAutoriza) { this.quimicoAutoriza = quimicoAutoriza; }

    public int getIdDerivada() { return idDerivada; }
    public void setIdDerivada(int idDerivada) { this.idDerivada = idDerivada; }

    public int getIdVenta() { return idVenta; }
    public void setIdVenta(int idVenta) { this.idVenta = idVenta; }

    public LocalDateTime getFecha() { return fecha; }
    public void setFecha(LocalDateTime fecha) { this.fecha = fecha; }

    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }

    public EstadoVenta getEstado() { return estado; }
    public void setEstado(EstadoVenta estado) { this.estado = estado; }

    public IVendedor getVendedor() { return vendedor; }
    public void setVendedor(IVendedor vendedor) { this.vendedor = vendedor; }

    public Cliente getCliente() { return cliente; }
    public void setCliente(Cliente cliente) { this.cliente = cliente; }

    public Receta getReceta() { return receta; }
    public void setReceta(Receta receta) { this.receta = receta; }

    public MotivoAnulacion getMotivo() { return motivo; }
    public void setMotivo(MotivoAnulacion motivo) { this.motivo = motivo; }

    public IVendedor getSolicitante() { return solicitante; }
    public void setSolicitante(IVendedor solicitante) { this.solicitante = solicitante; }

    public IVendedor getAutorizador() { return autorizador; }
    public void setAutorizador(IVendedor autorizador) { this.autorizador = autorizador; }

    public LocalDateTime getFechaAnulacion() { return fechaAnulacion; }
    public void setFechaAnulacion(LocalDateTime fechaAnulacion) { this.fechaAnulacion = fechaAnulacion; }

    public List<DetalleVenta> getDetalles() { return detalles; }
    public List<Pago> getPagos() { return pagos; }

    public Comprobante getComprobante() { return comprobante; }
    public void setComprobante(Comprobante comprobante) { this.comprobante = comprobante; }

    public void agregarDetalle(DetalleVenta detalle) {
        detalles.add(detalle);
        total = calcularTotal();
    }

    public void agregarPago(Pago pago) {
        pagos.add(pago);
    }

    public double calcularTotal() {
        Dinero suma = Dinero.CERO;
        for (DetalleVenta d : detalles) {
            suma = suma.sumar(Dinero.de(d.getSubtotal()));
        }
        return suma.aDouble();
    }

    public boolean contieneControlado() {
        for (DetalleVenta d : detalles) {
            if (d.getMedicamento().isControlado()) {
                return true;
            }
        }
        return false;
    }

    public boolean exigeReceta() {
        for (DetalleVenta d : detalles) {
            if (d.getMedicamento().exigeReceta()) {
                return true;
            }
        }
        return false;
    }

    public int contarPagosRechazados() {
        int cuenta = 0;
        for (Pago p : pagos) {
            if (p.getEstado() == EstadoPago.RECHAZADO) {
                cuenta++;
            }
        }
        return cuenta;
    }

    // La anulación: solo una venta validada, con motivo y autorizada con el PIN del Administrador (RF32)
    public void anular(IVendedor solicitante, IVendedor autorizador,
                       MotivoAnulacion motivo, LocalDateTime fechaAnulacion) {
        if (estado != EstadoVenta.VALIDADA) {
            throw new AnulacionInvalidaException("Solo se puede anular una venta validada");
        }
        if (solicitante == null || autorizador == null || motivo == null) {
            throw new AnulacionInvalidaException("Faltan solicitante, autorizador o motivo");
        }
        this.solicitante = solicitante;
        this.autorizador = autorizador;
        this.motivo = motivo;
        this.fechaAnulacion = fechaAnulacion;
        this.estado = EstadoVenta.ANULADA;

        // Los pagos aprobados se reembolsan
        for (Pago p : pagos) {
            if (p.getEstado() == EstadoPago.APROBADO) {
                p.setEstado(EstadoPago.REEMBOLSADO);
            }
        }
        // El medicamento vuelve al stock
        for (DetalleVenta d : detalles) {
            d.getLote().reponerStock(d.getCantidad());
        }
        // El comprobante se queda, marcado como anulado
        if (comprobante != null) {
            comprobante.anular();
        }
    }
}