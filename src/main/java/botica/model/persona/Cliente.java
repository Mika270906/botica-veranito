package botica.model.persona;

import botica.model.catalogo.TipoDocumento;

public class Cliente extends Persona {
    private TipoDocumento tipoDocumento;
    private String nroDocumento;
    private String telefono;
    private String direccion;

    public Cliente(int id, String nombre, String apellido, TipoDocumento tipoDocumento,
                   String nroDocumento, String telefono, String direccion) {
        super(id, nombre, apellido);
        this.tipoDocumento = tipoDocumento;
        this.nroDocumento = nroDocumento;
        this.telefono = telefono;
        this.direccion = direccion;
    }

    public TipoDocumento getTipoDocumento() { return tipoDocumento; }
    public void setTipoDocumento(TipoDocumento tipoDocumento) { this.tipoDocumento = tipoDocumento; }

    public String getNroDocumento() { return nroDocumento; }
    public void setNroDocumento(String nroDocumento) { this.nroDocumento = nroDocumento; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = direccion; }

    // La factura solo se da a clientes con RUC
    public boolean tieneRuc() {
        return tipoDocumento != null && "Ruc".equalsIgnoreCase(tipoDocumento.getNombre());
    }

    @Override
    public String describir() {
        return "Cliente " + getNombreCompleto() + " (" + tipoDocumento.getNombre() + " " + nroDocumento + ")";
    }
}