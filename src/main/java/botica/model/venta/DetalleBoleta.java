package botica.model.venta;

public class DetalleBoleta {
    private int idDetalleBoleta;
    private String descripcion;
    private int cantidad;
    private double precioUnitario;

    public DetalleBoleta(int idDetalleBoleta, String descripcion, int cantidad, double precioUnitario) {
        this.idDetalleBoleta = idDetalleBoleta;
        this.descripcion = descripcion;
        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;
    }

    public int getIdDetalleBoleta() { return idDetalleBoleta; }
    public void setIdDetalleBoleta(int idDetalleBoleta) { this.idDetalleBoleta = idDetalleBoleta; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }

    public double getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(double precioUnitario) { this.precioUnitario = precioUnitario; }

    public double getSubtotal() { return cantidad * precioUnitario; }
}