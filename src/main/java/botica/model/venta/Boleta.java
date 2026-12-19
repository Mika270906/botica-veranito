package botica.model.venta;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Boleta extends Comprobante {
    private List<DetalleBoleta> detalles;

    public Boleta(int id, String serie, int numero, LocalDateTime fechaEmision,
                  double total, boolean anulada) {
        super(id, serie, numero, fechaEmision, total, anulada);
        this.detalles = new ArrayList<>();
    }

    public List<DetalleBoleta> getDetalles() { return detalles; }

    public void agregarDetalle(DetalleBoleta detalle) {
        detalles.add(detalle);
    }

    @Override
    public String getTipo() { return "Boleta"; }

    @Override
    public String describir() {
        return "Boleta " + getNumeroCompleto() + " - S/ " + String.format("%.2f", total)
                + (anulada ? " (ANULADA)" : "");
    }
}