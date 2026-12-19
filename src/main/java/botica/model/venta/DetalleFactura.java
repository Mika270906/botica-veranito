package botica.model.venta;

public class DetalleFactura {
    private int idDetalleFactura;
    private String descripcion;
    private int cantidad;
    private double precioUnitario;

    public DetalleFactura(int idDetalleFactura, String descripcion, int cantidad, double precioUnitario) {
        this.idDetalleFactura = idDetalleFactura;
        this.descripcion = descripcion;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
    }

    public int getIdDetalleFactura() { return idDetalleFactura; }
    public void setIdDetalleFactura(int idDetalleFactura) { this.idDetalleFactura = idDetalleFactura; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }

    public double getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(double precioUnitario) { this.precioUnitario = precioUnitario; }

    public double getSubtotal() { return cantidad * precioUnitario; }
}