package botica.model.venta;

import botica.util.Dinero;
import botica.model.contrato.IDescribible;
import java.time.LocalDateTime;

public abstract class Comprobante implements IDescribible {
    protected int id;
    protected String serie;
    protected int numero;
    protected LocalDateTime fechaEmision;
    protected double total;
    protected boolean anulada;

    public Comprobante(int id, String serie, int numero, LocalDateTime fechaEmision,
                       double total, boolean anulada) {
        this.id = id;
        this.serie = serie;
        this.numero = numero;
        this.fechaEmision = fechaEmision;
        this.total = total;
        this.anulada = anulada;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getSerie() { return serie; }
    public void setSerie(String serie) { this.serie = serie; }

    public int getNumero() { return numero; }
    public void setNumero(int numero) { this.numero = numero; }

    public LocalDateTime getFechaEmision() { return fechaEmision; }
    public void setFechaEmision(LocalDateTime fechaEmision) { this.fechaEmision = fechaEmision; }

    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }

    public boolean isAnulada() { return anulada; }
    public void setAnulada(boolean anulada) { this.anulada = anulada; }

    public String getNumeroCompleto() {
        return serie + "-" + numero;
    }

    // El total ya incluye IGV, aquí se separa
    public double getSubtotal() {
        return Dinero.de(total).gravada().aDouble();
    }

    public double getIgv() {
        return Dinero.de(total).igv().aDouble();
    }

    public void anular() {
        anulada = true;
    }

    // Cada hijo lo escribe a su manera (override)
    public abstract String getTipo();

    @Override
    public abstract String describir();
}