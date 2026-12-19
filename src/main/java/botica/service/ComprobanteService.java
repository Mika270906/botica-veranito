package botica.service;

import botica.util.Dinero;
import botica.exception.DatosInvalidosException;
import botica.model.reporte.DatosComprobante;
import botica.model.reporte.LineaComprobante;
import botica.repository.ComprobanteRepository;
import botica.util.DatosNegocio;
import botica.util.NumeroALetras;
import java.time.format.DateTimeFormatter;

public class ComprobanteService {

    private static final int ANCHO = 47;
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private final ComprobanteRepository comprobanteRepository;

    public ComprobanteService(ComprobanteRepository comprobanteRepository) {
        this.comprobanteRepository = comprobanteRepository;
    }

    // Datos del comprobante para mostrarlo con el formato del HTML (null si no se emitió)
    public DatosComprobante datos(int idVenta) {
        return comprobanteRepository.buscarPorVenta(idVenta);
    }

    // Sin datos de pago en efectivo (tarjeta, yape, reimpresion)
    public String generarTexto(int idVenta) {
        return generarTexto(idVenta, -1);
    }

    // pagoCon = lo que entrego el cliente en efectivo; si es menor que cero no se imprime Pago con / Vuelto
    public String generarTexto(int idVenta, double pagoCon) {
        DatosComprobante d = comprobanteRepository.buscarPorVenta(idVenta);
        if (d == null) {
            throw new DatosInvalidosException("La venta " + idVenta + " no tiene boleta ni factura emitida");
        }

        Dinero[] partes = Dinero.de(d.getTotal()).separarIgv();
        double gravada = partes[0].aDouble();
        double igv = partes[1].aDouble();
        String linea = "-".repeat(ANCHO);
        StringBuilder sb = new StringBuilder();

        sb.append(centrar(DatosNegocio.NOMBRE_COMERCIAL)).append('\n');
        sb.append(centrar(DatosNegocio.RAZON_SOCIAL)).append('\n');
        sb.append(centrar("RUC: " + DatosNegocio.RUC)).append('\n');
        sb.append(centrar(DatosNegocio.DIRECCION)).append('\n');
        sb.append(centrar("Tel: " + DatosNegocio.TELEFONO)).append('\n');
        sb.append(linea).append('\n');
        boolean esFactura = "FACTURA".equalsIgnoreCase(d.getTipo());
        sb.append(centrar(esFactura ? "FACTURA ELECTRONICA" : "BOLETA DE VENTA ELECTRONICA")).append('\n');
        sb.append(centrar(String.format("%s-%08d", d.getSerie(), d.getNumero()))).append('\n');
        if ("Anulada".equals(d.getEstadoVenta())) {
            sb.append(centrar("*** ANULADA ***")).append('\n');
        }
        sb.append(linea).append('\n');
        sb.append("Fecha:    ").append(d.getFecha() == null ? "-" : d.getFecha().format(FORMATO_FECHA)).append('\n');
        sb.append("Vendedor: ").append(d.getVendedor()).append('\n');
        if (d.getCliente() == null) {
            sb.append("Cliente:  CLIENTE VARIOS\n");
        } else if (esFactura) {
            sb.append("Razon social: ").append(d.getCliente().trim()).append('\n');
            sb.append("RUC: ").append(d.getNroDocumento()).append('\n');
            if (d.getDireccion() != null && !d.getDireccion().isBlank()) {
                sb.append("Direccion: ").append(d.getDireccion().trim()).append('\n');
            }
        } else {
            sb.append("Cliente:  ").append(d.getCliente().trim()).append('\n');
            sb.append(d.getTipoDocumento().toUpperCase()).append(": ").append(d.getNroDocumento()).append('\n');
        }
        if (d.getPuntos() != null) {
            sb.append("Puntos acumulados: ").append(d.getPuntos()).append('\n');
        }
        sb.append("Forma de pago: ").append(d.getFormaPago()).append('\n');
        sb.append(linea).append('\n');
        sb.append(String.format("%-4s %-18s %-8s %6s %7s%n", "Cant", "Descripcion", "Marca", "P.Unit", "S.Total"));
        sb.append(linea).append('\n');
        for (LineaComprobante l : d.getLineas()) {
            sb.append(String.format("%4d %-18s %-8s %6.2f %7.2f%n",
                    l.getCantidad(), cortar(l.getDescripcion(), 18), cortar(l.getMarca(), 8),
                    l.getPrecioUnitario(), l.getSubtotal()));
        }
        sb.append(linea).append('\n');
        sb.append(derecha("Gravada", gravada)).append('\n');
        sb.append(derecha("Inafecto", 0)).append('\n');
        sb.append(derecha("IGV (18%)", igv)).append('\n');
        sb.append(derecha("ICBPER", 0)).append('\n');
        sb.append(derecha("TOTAL S/", d.getTotal())).append('\n');
        sb.append(linea).append('\n');
        sb.append(NumeroALetras.convertir(d.getTotal())).append('\n');
        if (pagoCon >= d.getTotal() && "Efectivo".equalsIgnoreCase(d.getFormaPago())) {
            sb.append(derecha("Pago con S/", pagoCon)).append('\n');
            double vuelto = Dinero.de(pagoCon).restar(Dinero.de(d.getTotal())).aDouble();
            sb.append(derecha("Vuelto S/", vuelto)).append('\n');
        }
        sb.append(linea).append('\n');
        sb.append(centrar("NO SE ACEPTAN CAMBIOS NI DEVOLUCIONES")).append('\n');
        sb.append(centrar("REPRESENTACION IMPRESA DE " + (esFactura ? "LA FACTURA" : "LA BOLETA DE VENTA"))).append('\n');
        sb.append(centrar("ELECTRONICA")).append('\n');
        sb.append(centrar("Gracias por su compra")).append('\n');
        return sb.toString();
    }

    private double redondear(double valor) {
        return Math.round(valor * 100.0) / 100.0;
    }

    private String centrar(String texto) {
        if (texto.length() >= ANCHO) {
            return texto;
        }
        return " ".repeat((ANCHO - texto.length()) / 2) + texto;
    }

    private String derecha(String etiqueta, double monto) {
        return String.format("%-" + (ANCHO - 12) + "s%12.2f", etiqueta, monto);
    }

    private String cortar(String texto, int max) {
        if (texto == null) {
            return "";
        }
        return texto.length() <= max ? texto : texto.substring(0, max);
    }
}