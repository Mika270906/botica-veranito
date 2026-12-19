package botica.model.reporte;

public class LineaReposicion {

    private String medicamento;
    private int stockActual;
    private int stockMinimo;

    public LineaReposicion(String medicamento, int stockActual, int stockMinimo) {
        this.medicamento = medicamento;
        this.stockActual = stockActual;
        this.stockMinimo = stockMinimo;
    }

    // Regla simple: reponer hasta tener el doble del minimo
    public int getCantidadSugerida() {
        return Math.max(1, stockMinimo * 2 - stockActual);
    }

    public String getMedicamento() { return medicamento; }
    public void setMedicamento(String medicamento) { this.medicamento = medicamento; }

    public int getStockActual() { return stockActual; }
    public void setStockActual(int stockActual) { this.stockActual = stockActual; }

    public int getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(int stockMinimo) { this.stockMinimo = stockMinimo; }
}