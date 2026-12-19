package botica.model.persona;

import botica.model.catalogo.TipoContrato;
import botica.model.contrato.IContrato;
import botica.model.contrato.IVendedor;

public class Tecnico extends Persona implements IVendedor, IContrato {
    private String dni;
    private String usuario;
    private String contrasena;
    private TipoContrato tipoContrato;

    public Tecnico(int id, String nombre, String apellido, String dni,
                   String usuario, String contrasena, TipoContrato tipoContrato) {
        super(id, nombre, apellido);
        this.dni = dni;
        this.usuario = usuario;
        this.contrasena = contrasena;
        this.tipoContrato = tipoContrato;
    }

    public String getDni() { return dni; }
    public void setDni(String dni) { this.dni = dni; }

    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }

    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }

    public void setTipoContrato(TipoContrato tipoContrato) { this.tipoContrato = tipoContrato; }

    @Override
    public TipoContrato getTipoContrato() { return tipoContrato; }

    @Override
    public String getCargo() { return "Técnico"; }

    // El técnico vende todo menos los controlados
    @Override
    public boolean puedeVender(boolean esControlado) { return !esControlado; }

    @Override
    public String describir() {
        return "Técnico " + getNombreCompleto();
    }
}