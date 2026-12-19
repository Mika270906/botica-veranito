package botica.model.venta;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Factura extends Comprobante {
    private List<DetalleFactura> detalles;

    public Factura(int id, String serie, int numero, LocalDateTime fechaEmision,
                   double total, boolean anulada) {
        super(id, serie, numero, fechaEmision, total, anulada);
        this.detalles = new ArrayList<>();
    }

    public List<DetalleFactura> getDetalles() { return detalles; }

    public void agregarDetalle(DetalleFactura detalle) {
        detalles.add(detalle);
    }

    @Override
    public String getTipo() { return "Factura"; }

    @Override
    public String describir() {
        return "Factura " + getNumeroCompleto() + " - S/ " + String.format("%.2f", total)
                + (anulada ? " (ANULADA)" : "");
    }
}