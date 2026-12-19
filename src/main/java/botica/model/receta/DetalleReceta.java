package botica.model.receta;

import botica.model.catalogo.Medicamento;

public class DetalleReceta {
    private int idDetalleReceta;
    private int cantidad;
    private String indicaciones;
    private Medicamento medicamento;

    public DetalleReceta(int idDetalleReceta, int cantidad, String indicaciones,
                         Medicamento medicamento) {
        this.idDetalleReceta = idDetalleReceta;
        this.cantidad = cantidad;
        this.indicaciones = indicaciones;
        this.medicamento = medicamento;
    }

    public int getIdDetalleReceta() { return idDetalleReceta; }
    public void setIdDetalleReceta(int idDetalleReceta) { this.idDetalleReceta = idDetalleReceta; }

    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }

    public String getIndicaciones() { return indicaciones; }
    public void setIndicaciones(String indicaciones) { this.indicaciones = indicaciones; }

    public Medicamento getMedicamento() { return medicamento; }
    public void setMedicamento(Medicamento medicamento) { this.medicamento = medicamento; }
}