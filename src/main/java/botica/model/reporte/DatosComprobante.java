package botica.model.reporte;

import java.time.LocalDateTime;
import java.util.List;

public class DatosComprobante {

    private final String tipo;
    private final String serie;
    private final int numero;
    private final LocalDateTime fecha;
    private final String estadoVenta;
    private final String vendedor;
    private final String cliente;
    private final String tipoDocumento;
    private final String nroDocumento;
    private final Integer puntos;
    private final String formaPago;
    private final double total;
    private final List<LineaComprobante> lineas;
    private final String direccion;

    public DatosComprobante(String tipo, String serie, int numero, LocalDateTime fecha, String estadoVenta,
            String vendedor, String cliente, String tipoDocumento, String nroDocumento, Integer puntos,
            String formaPago, double total, List<LineaComprobante> lineas, String direccion) {
        this.tipo = tipo;
        this.serie = serie;
        this.numero = numero;
        this.fecha = fecha;
        this.estadoVenta = estadoVenta;
        this.vendedor = vendedor;
        this.cliente = cliente;
        this.tipoDocumento = tipoDocumento;
        this.nroDocumento = nroDocumento;
        this.puntos = puntos;
        this.formaPago = formaPago;
        this.total = total;
        this.lineas = lineas;
        this.direccion = direccion;
    }

    public String getDireccion() {
        return direccion;
    }

    public String getTipo() {
        return tipo;
    }

    public String getSerie() {
        return serie;
    }

    public int getNumero() {
        return numero;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public String getEstadoVenta() {
        return estadoVenta;
    }

    public String getVendedor() {
        return vendedor;
    }

    public String getCliente() {
        return cliente;
    }

    public String getTipoDocumento() {
        return tipoDocumento;
    }

    public String getNroDocumento() {
        return nroDocumento;
    }

    // null si el cliente no tiene DNI
    public Integer getPuntos() {
        return puntos;
    }

    public String getFormaPago() {
        return formaPago;
    }

    public double getTotal() {
        return total;
    }

    public List<LineaComprobante> getLineas() {
        return lineas;
    }
}