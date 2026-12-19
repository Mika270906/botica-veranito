package botica.model.reporte;

import java.time.LocalDate;

public class LineaVencimiento {

    private String medicamento;
    private String lote;
    private LocalDate fechaVencimiento;
    private int cantidad;
    private long diasRestantes;

    public LineaVencimiento(String medicamento, String lote, LocalDate fechaVencimiento,
                            int cantidad, long diasRestantes) {
        this.medicamento = medicamento;
        this.lote = lote;
        this.fechaVencimiento = fechaVencimiento;
        this.cantidad = cantidad;
        this.diasRestantes = diasRestantes;
    }

    public String getMedicamento() { return medicamento; }
    public void setMedicamento(String medicamento) { this.medicamento = medicamento; }

    public String getLote() { return lote; }
    public void setLote(String lote) { this.lote = lote; }

    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate fechaVencimiento) { this.fechaVencimiento = fechaVencimiento; }

    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }

    public long getDiasRestantes() { return diasRestantes; }
    public void setDiasRestantes(long diasRestantes) { this.diasRestantes = diasRestantes; }
}