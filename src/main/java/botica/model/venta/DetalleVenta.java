package botica.model.venta;

import botica.util.Dinero;
import botica.model.catalogo.DetalleMedicamento;
import botica.model.catalogo.Medicamento;

public class DetalleVenta {
    private int idDetalleVenta;
    private int cantidad;
    private double precioUnitario;
    private DetalleMedicamento lote;

    public DetalleVenta(int idDetalleVenta, int cantidad, double precioUnitario,
                        DetalleMedicamento lote) {
        this.idDetalleVenta = idDetalleVenta;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
        this.lote = lote;
    }

    public int getIdDetalleVenta() { return idDetalleVenta; }
    public void setIdDetalleVenta(int idDetalleVenta) { this.idDetalleVenta = idDetalleVenta; }

    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }

    public double getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(double precioUnitario) { this.precioUnitario = precioUnitario; }

    public DetalleMedicamento getLote() { return lote; }
    public void setLote(DetalleMedicamento lote) { this.lote = lote; }

    public Medicamento getMedicamento() { return lote.getMedicamento(); }

    public double getSubtotal() { return Dinero.de(precioUnitario).multiplicar(cantidad).aDouble(); }
}