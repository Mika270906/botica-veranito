package botica.model.persona;

import botica.model.contrato.IDescribible;

public abstract class Persona implements IDescribible {
    protected int id;
    protected String nombre;
    protected String apellido;
    protected String correo;
    protected String telefono;

    public Persona(int id, String nombre, String apellido) {
        this.id = id;
        this.nombre = nombre;
        this.apellido = apellido;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }

    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }

    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }

    public String getNombreCompleto() {
        return getNombreCompleto(false);
    }

    public String getNombreCompleto(boolean apellidoPrimero) {
        if (apellido == null || apellido.isEmpty()) {
            return nombre;
        }
        return apellidoPrimero ? apellido + ", " + nombre : nombre + " " + apellido;
    }

    @Override
    public abstract String describir();
}