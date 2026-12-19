package botica.model.catalogo;

import botica.exception.StockInsuficienteException;
import java.time.LocalDate;

public class DetalleMedicamento {
    private int idDetalleMedicamento;
    private String nroLote;
    private LocalDate fechaVencimiento;
    private int stockActual;
    private Medicamento medicamento;

    public DetalleMedicamento(int idDetalleMedicamento, String nroLote,
                              LocalDate fechaVencimiento, int stockActual,
                              Medicamento medicamento) {
        this.idDetalleMedicamento = idDetalleMedicamento;
        this.nroLote = nroLote;
        this.fechaVencimiento = fechaVencimiento;
        this.stockActual = stockActual;
        this.medicamento = medicamento;
    }

    public int getIdDetalleMedicamento() { return idDetalleMedicamento; }
    public void setIdDetalleMedicamento(int idDetalleMedicamento) { this.idDetalleMedicamento = idDetalleMedicamento; }

    public String getNroLote() { return nroLote; }
    public void setNroLote(String nroLote) { this.nroLote = nroLote; }

    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }

    public int getStockActual() { return stockActual; }
    public void setStockActual(int stockActual) { this.stockActual = stockActual; }

    public Medicamento getMedicamento() { return medicamento; }
    public void setMedicamento(Medicamento medicamento) { this.medicamento = medicamento; }

    public boolean estaVencido(LocalDate hoy) {
        return !fechaVencimiento.isAfter(hoy);
    }

    public boolean tieneStock(int cantidad) {
        return stockActual >= cantidad;
    }

    public void descontarStock(int cantidad) {
        if (!tieneStock(cantidad)) {
            throw new StockInsuficienteException("Stock insuficiente en el lote " + nroLote);
        }
        stockActual -= cantidad;
    }

    public void reponerStock(int cantidad) {
        stockActual += cantidad;
    }
}