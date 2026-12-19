package botica.model.catalogo;

/** Una tarjeta del Catálogo de Ventas: el medicamento, su foto y el stock vendible (lotes sin vencer). */
public class ItemCatalogo {
    private final Medicamento medicamento;
    private final String urlImagen;
    private final int stock;
    private final String marca;
    private final String ubicacion;   // lado / estante / nivel del anaquel

    public ItemCatalogo(Medicamento medicamento, String urlImagen, int stock, String marca, String ubicacion) {
        this.medicamento = medicamento;
        this.urlImagen = urlImagen;
        this.stock = stock;
        this.marca = marca;
        this.ubicacion = ubicacion;
    }

    public String getMarca() { return marca; }
    public String getUbicacion() { return ubicacion; }

    public Medicamento getMedicamento() { return medicamento; }
    public String getUrlImagen() { return urlImagen; }
    public int getStock() { return stock; }

    public boolean isAgotado() { return stock <= 0; }

    public boolean isStockBajo() { return stock > 0 && stock <= medicamento.getStockMinimo(); }

    /** "Panadol 500 mg"; si la concentración es "N/A" solo el nombre. */
    public String getNombreMostrado() {
        String c = medicamento.getConcentracion();
        if (c == null || c.isBlank() || c.equalsIgnoreCase("N/A")) {
            return medicamento.getNombre();
        }
        // si el nombre ya trae la concentración ("Agua Oxigenada 500ml"), no se repite
        String n = medicamento.getNombre().replace(" ", "").toLowerCase();
        if (n.contains(c.replace(" ", "").toLowerCase())) {
            return medicamento.getNombre();
        }
        return medicamento.getNombre() + " " + c;
    }
}
