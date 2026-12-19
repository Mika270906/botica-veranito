package botica.model.catalogo;

/** Proveedor (laboratorio o droguería) al que se le hacen los pedidos y del que se recibe mercadería. */
public record Proveedor(int idProveedor, String razonSocial, String ruc, String telefono, String correo,
                        String direccion, boolean activo) {

    @Override
    public String toString() {
        return razonSocial + " · RUC " + ruc;
    }
}
