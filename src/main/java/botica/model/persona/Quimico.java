package botica.model.persona;

import botica.model.catalogo.TipoContrato;
import botica.model.contrato.IContrato;
import botica.model.contrato.IVendedor;

public class Quimico extends Persona implements IVendedor, IContrato {
    private String dni;
    private String nroColegiatura;
    private String usuario;
    private String contrasena;
    private TipoContrato tipoContrato;

    public Quimico(int id, String nombre, String apellido, String dni,
                   String nroColegiatura, String usuario, String contrasena,
                   TipoContrato tipoContrato) {
        super(id, nombre, apellido);
        this.dni = dni;
        this.nroColegiatura = nroColegiatura;
        this.usuario = usuario;
        this.contrasena = contrasena;
        this.tipoContrato = tipoContrato;
    }

    public String getDni() { return dni; }
    public void setDni(String dni) { this.dni = dni; }

    public String getNroColegiatura() { return nroColegiatura; }
    public void setNroColegiatura(String nroColegiatura) { this.nroColegiatura = nroColegiatura; }

    public String getUsuario() { return usuario; }
    public void setUsuario(String usuario) { this.usuario = usuario; }

    public String getContrasena() { return contrasena; }
    public void setContrasena(String contrasena) { this.contrasena = contrasena; }

    public void setTipoContrato(TipoContrato tipoContrato) { this.tipoContrato = tipoContrato; }

    @Override
    public TipoContrato getTipoContrato() { return tipoContrato; }

    @Override
    public String getCargo() { return "Químico"; }

    // El químico puede vender todo, también los controlados
    @Override
    public boolean puedeVender(boolean esControlado) { return true; }

    @Override
    public String describir() {
        return "Químico " + getNombreCompleto() + " (Colegiatura " + nroColegiatura + ")";
    }
}