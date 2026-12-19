package botica.model.reporte;

public class LineaComprobante {

    private final int cantidad;
    private final String descripcion;
    private final String marca;
    private final double precioUnitario;
    private final double subtotal;

    public LineaComprobante(int cantidad, String descripcion, String marca, double precioUnitario, double subtotal) {
        this.cantidad = cantidad;
        this.descripcion = descripcion;
        this.marca = marca;
        this.precioUnitario = precioUnitario;
        this.subtotal = subtotal;
    }

    public int getCantidad() {
        return cantidad;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public String getMarca() {
        return marca;
    }

    public double getPrecioUnitario() {
        return precioUnitario;
    }

    public double getSubtotal() {
        return subtotal;
    }
}