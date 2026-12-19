package botica.model.catalogo;

import botica.model.contrato.IDescribible;

public class Medicamento implements IDescribible {
    private int idMedicamento;
    private String codigoBarras;
    private String nombre;
    private String presentacion;
    private String concentracion;
    private String principioActivo;
    private double precio;
    private int stockMinimo;
    private boolean requiereReceta;
    private boolean controlado;
    private Categoria categoria;

    public Medicamento(int idMedicamento, String codigoBarras, String nombre,
                       String presentacion, String concentracion, String principioActivo,
                       double precio, int stockMinimo, boolean requiereReceta,
                       boolean controlado, Categoria categoria) {
        this.idMedicamento = idMedicamento;
        this.codigoBarras = codigoBarras;
        this.nombre = nombre;
        this.presentacion = presentacion;
        this.concentracion = concentracion;
        this.principioActivo = principioActivo;
        this.precio = precio;
        this.stockMinimo = stockMinimo;
        this.requiereReceta = requiereReceta;
        this.controlado = controlado;
        this.categoria = categoria;
    }

    public int getIdMedicamento() { return idMedicamento; }
    public void setIdMedicamento(int idMedicamento) { this.idMedicamento = idMedicamento; }

    public String getCodigoBarras() { return codigoBarras; }
    public void setCodigoBarras(String codigoBarras) { this.codigoBarras = codigoBarras; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getPresentacion() { return presentacion; }
    public void setPresentacion(String presentacion) { this.presentacion = presentacion; }

    public String getConcentracion() { return concentracion; }
    public void setConcentracion(String concentracion) { this.concentracion = concentracion; }

    public String getPrincipioActivo() { return principioActivo; }
    public void setPrincipioActivo(String principioActivo) { this.principioActivo = principioActivo; }

    public double getPrecio() { return precio; }
    public void setPrecio(double precio) { this.precio = precio; }

    public int getStockMinimo() { return stockMinimo; }
    public void setStockMinimo(int stockMinimo) { this.stockMinimo = stockMinimo; }

    public boolean isRequiereReceta() { return requiereReceta; }
    public void setRequiereReceta(boolean requiereReceta) { this.requiereReceta = requiereReceta; }

    public boolean isControlado() { return controlado; }
    public void setControlado(boolean controlado) { this.controlado = controlado; }

    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }

    // Un controlado siempre necesita receta
    public boolean exigeReceta() {
        return requiereReceta || controlado;
    }

    // Un controlado solo lo despacha un Químico
    public boolean exigeQuimico() {
        return controlado;
    }

    @Override
    public String describir() {
        return nombre + " " + concentracion + " (" + presentacion + ")";
    }
}