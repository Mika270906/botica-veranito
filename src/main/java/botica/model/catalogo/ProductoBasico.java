package botica.model.catalogo;

public class ProductoBasico {

    private int idMedicamento;
    private String codigoBarras;
    private String nombre;
    private String presentacion;
    private String concentracion;
    private String principioActivo;
    private double precio;
    private int stockMinimo;
    private boolean requiereReceta;
    private boolean esControlado;
    private int idCategoria;

    // Constructor completo (para registrar un producto nuevo)
    public ProductoBasico(int idMedicamento, String codigoBarras, String nombre, String presentacion,
                          String concentracion, String principioActivo, double precio, int stockMinimo,
                          boolean requiereReceta, boolean esControlado, int idCategoria) {
        this.idMedicamento = idMedicamento;
        this.codigoBarras = codigoBarras;
        this.nombre = nombre;
        this.presentacion = presentacion;
        this.concentracion = concentracion;
        this.principioActivo = principioActivo;
        this.precio = precio;
        this.stockMinimo = stockMinimo;
        this.requiereReceta = requiereReceta;
        this.esControlado = esControlado;
        this.idCategoria = idCategoria;
    }

    // Overload: solo para mostrar un producto ya existente
    public ProductoBasico(int idMedicamento, String codigoBarras, String nombre,
                          String presentacion, String concentracion) {
        this(idMedicamento, codigoBarras, nombre, presentacion, concentracion,
                null, 0.0, 0, false, false, 0);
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

    public boolean isEsControlado() { return esControlado; }
    public void setEsControlado(boolean esControlado) { this.esControlado = esControlado; }

    public int getIdCategoria() { return idCategoria; }
    public void setIdCategoria(int idCategoria) { this.idCategoria = idCategoria; }
}