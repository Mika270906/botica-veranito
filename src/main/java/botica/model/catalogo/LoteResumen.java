package botica.model.catalogo;

import java.time.LocalDate;

public class LoteResumen {

    private int idLote;
    private int idMedicamento;
    private String medicamento;
    private String nroLote;
    private LocalDate fechaVencimiento;
    private int stockActual;
    private int stockCuarentena;

    public LoteResumen(int idLote, int idMedicamento, String medicamento, String nroLote,
                       LocalDate fechaVencimiento, int stockActual, int stockCuarentena) {
        this.idLote = idLote;
        this.idMedicamento = idMedicamento;
        this.medicamento = medicamento;
        this.nroLote = nroLote;
        this.fechaVencimiento = fechaVencimiento;
        this.stockActual = stockActual;
        this.stockCuarentena = stockCuarentena;
    }

    public boolean estaVencido() {
        return fechaVencimiento.isBefore(LocalDate.now());
    }

    public int getIdLote() { return idLote; }
    public void setIdLote(int idLote) { this.idLote = idLote; }

    public int getIdMedicamento() { return idMedicamento; }
    public void setIdMedicamento(int idMedicamento) { this.idMedicamento = idMedicamento; }

    public String getMedicamento() { return medicamento; }
    public void setMedicamento(String medicamento) { this.medicamento = medicamento; }

    public String getNroLote() { return nroLote; }
    public void setNroLote(String nroLote) { this.nroLote = nroLote; }

    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }

    public int getStockActual() { return stockActual; }
    public void setStockActual(int stockActual) { this.stockActual = stockActual; }

    public int getStockCuarentena() { return stockCuarentena; }
    public void setStockCuarentena(int stockCuarentena) { this.stockCuarentena = stockCuarentena; }
}