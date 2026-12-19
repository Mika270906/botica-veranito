package botica.model.reporte;

public class Sustituto {

    private int idMedicamento;
    private String nombre;
    private String marca;
    private String presentacion;
    private String concentracion;
    private double precio;
    private double ahorro;
    private int stockDisponible;
    private boolean requiereReceta;
    private boolean esControlado;

    public Sustituto(int idMedicamento, String nombre, String marca, String presentacion, String concentracion,
                     double precio, double ahorro, int stockDisponible, boolean requiereReceta,
                     boolean esControlado) {
        this.idMedicamento = idMedicamento;
        this.nombre = nombre;
        this.marca = marca;
        this.presentacion = presentacion;
        this.concentracion = concentracion;
        this.precio = precio;
        this.ahorro = ahorro;
        this.stockDisponible = stockDisponible;
        this.requiereReceta = requiereReceta;
        this.esControlado = esControlado;
    }

    public int getIdMedicamento() { return idMedicamento; }
    public void setIdMedicamento(int idMedicamento) { this.idMedicamento = idMedicamento; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getMarca() { return marca; }
    public void setMarca(String marca) { this.marca = marca; }

    public String getPresentacion() { return presentacion; }
    public void setPresentacion(String presentacion) { this.presentacion = presentacion; }

    public String getConcentracion() { return concentracion; }
    public void setConcentracion(String concentracion) { this.concentracion = concentracion; }

    public double getPrecio() { return precio; }
    public void setPrecio(double precio) { this.precio = precio; }

    // Positivo: el cliente ahorra. Negativo: el sustituto cuesta mas que el pedido.
    public double getAhorro() { return ahorro; }
    public void setAhorro(double ahorro) { this.ahorro = ahorro; }

    public int getStockDisponible() { return stockDisponible; }
    public void setStockDisponible(int stockDisponible) { this.stockDisponible = stockDisponible; }

    public boolean isRequiereReceta() { return requiereReceta; }
    public void setRequiereReceta(boolean requiereReceta) { this.requiereReceta = requiereReceta; }

    public boolean isEsControlado() { return esControlado; }
    public void setEsControlado(boolean esControlado) { this.esControlado = esControlado; }
}