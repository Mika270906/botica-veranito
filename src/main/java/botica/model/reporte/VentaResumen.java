package botica.model.reporte;

import java.time.LocalDateTime;

/** Fila de "Anular o Corregir Venta". */
public class VentaResumen {
    private final int idVenta;
    private final LocalDateTime fecha;
    private final String estado;          // Validada / Anulada (como en la base de datos)
    private final double total;
    private final String comprobante;     // B001-000012 o F001-000003 (o "-")
    private final String cliente;         // null = Cliente varios
    private final String documento;       // "DNI: 45678901" / "RUC: 2012..." o null
    private final String empleado;
    private final String tipoPago;

    public VentaResumen(int idVenta, LocalDateTime fecha, String estado, double total, String comprobante,
                        String cliente, String documento, String empleado, String tipoPago) {
        this.idVenta = idVenta;
        this.fecha = fecha;
        this.estado = estado;
        this.total = total;
        this.comprobante = comprobante;
        this.cliente = cliente;
        this.documento = documento;
        this.empleado = empleado;
        this.tipoPago = tipoPago;
    }

    public int getIdVenta() { return idVenta; }
    public LocalDateTime getFecha() { return fecha; }
    public String getEstado() { return estado; }
    public double getTotal() { return total; }
    public String getComprobante() { return comprobante; }
    public String getCliente() { return cliente; }
    public String getDocumento() { return documento; }
    public String getEmpleado() { return empleado; }
    public String getTipoPago() { return tipoPago; }

    public boolean isAnulada() { return "Anulada".equalsIgnoreCase(estado); }
    public boolean isFactura() { return comprobante != null && comprobante.startsWith("F"); }
}
