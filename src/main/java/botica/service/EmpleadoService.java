package botica.service;

import botica.exception.DatosInvalidosException;
import botica.exception.VendedorNoAutorizadoException;
import botica.model.contrato.IVendedor;
import botica.model.persona.Persona;
import botica.model.persona.Administrador;
import botica.model.persona.Quimico;
import botica.model.persona.Tecnico;
import botica.repository.EmpleadoRepository;

public class EmpleadoService {
    private final EmpleadoRepository empleadoRepository;

    public EmpleadoService(EmpleadoRepository empleadoRepository) {
        this.empleadoRepository = empleadoRepository;
    }

    public IVendedor iniciarSesion(String usuario, String contrasena) {
        if (usuario == null || usuario.isBlank() || contrasena == null || contrasena.isBlank()) {
            throw new DatosInvalidosException("Ingresa tu usuario y tu contraseña");
        }
        IVendedor vendedor = empleadoRepository.autenticar(usuario.trim(), contrasena);
        if (vendedor == null) {
            throw new VendedorNoAutorizadoException("Usuario o contraseña incorrectos");
        }
        return vendedor;
    }

    public Quimico autorizarQuimico(String usuario, String contrasena) {
        IVendedor vendedor = iniciarSesion(usuario, contrasena);
        if (!(vendedor instanceof Quimico)) {
            throw new VendedorNoAutorizadoException("Solo un Químico puede autorizar esta operación");
        }
        return (Quimico) vendedor;
    }

    public java.util.List<IVendedor> listarAutorizadores() {
        return empleadoRepository.listarAutorizadores();
    }

    /** RF32: la anulación la autoriza un Químico o el Administrador, con su propio PIN. */
    public IVendedor autorizarAnulacion(int idAutorizador, String pin) {
        if (idAutorizador <= 0) {
            throw new DatosInvalidosException("Elige quién autoriza la anulación.");
        }
        if (pin == null || !pin.matches("\\d{4,6}")) {
            throw new DatosInvalidosException("Ingresa tu PIN (4 a 6 dígitos).");
        }
        IVendedor autorizador = empleadoRepository.autenticarPin(idAutorizador, pin);
        if (autorizador == null) {
            throw new VendedorNoAutorizadoException("PIN incorrecto.");
        }
        return autorizador;
    }

    public boolean tienePin(IVendedor vendedor) {
        return empleadoRepository.tienePin(vendedor.getId());
    }

    public void cambiarPin(IVendedor vendedor, String claveActual, String nuevoPin, String repetir) {
        if (!(vendedor instanceof Administrador) && !(vendedor instanceof Quimico)) {
            throw new VendedorNoAutorizadoException("Solo el Químico y el Administrador tienen PIN.");
        }
        if (claveActual == null || !EmpleadoRepository.hashear(claveActual).equals(obtenerClave(vendedor))) {
            throw new DatosInvalidosException("La contraseña actual no es correcta.");
        }
        if (nuevoPin == null || !nuevoPin.matches("\\d{4,6}")) {
            throw new DatosInvalidosException("El PIN debe tener de 4 a 6 dígitos.");
        }
        if (!nuevoPin.equals(repetir)) {
            throw new DatosInvalidosException("Los PIN no coinciden.");
        }
        empleadoRepository.cambiarPin(vendedor.getId(), nuevoPin);
    }

    public void actualizarPerfil(IVendedor vendedor, String nombre, String apellido, String correo, String telefono) {
        if (nombre == null || nombre.isBlank() || apellido == null || apellido.isBlank()) {
            throw new DatosInvalidosException("Ingrese nombre y apellido.");
        }
        String cor = correo == null ? "" : correo.trim();
        if (!cor.isEmpty() && !cor.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new DatosInvalidosException("El correo no tiene un formato válido.");
        }
        String tel = telefono == null ? "" : telefono.trim();
        if (!tel.isEmpty() && !tel.matches("^\\d{9}$")) {
            throw new DatosInvalidosException("El teléfono debe tener 9 dígitos.");
        }
        empleadoRepository.actualizarPerfil(vendedor.getId(), nombre.trim(), apellido.trim(), cor, tel);
        if (vendedor instanceof Persona p) {
            p.setNombre(nombre.trim());
            p.setApellido(apellido.trim());
            p.setCorreo(cor.isEmpty() ? null : cor);
            p.setTelefono(tel.isEmpty() ? null : tel);
        }
    }

    public void cambiarContrasena(IVendedor vendedor, String actual, String nueva, String repetir) {
        String claveGuardada = obtenerClave(vendedor);
        if (actual == null || !EmpleadoRepository.hashear(actual).equals(claveGuardada)) {
            throw new DatosInvalidosException("La contraseña actual no es correcta.");
        }
        if (nueva == null || nueva.length() < 6) {
            throw new DatosInvalidosException("La nueva contraseña debe tener al menos 6 caracteres.");
        }
        if (!nueva.equals(repetir)) {
            throw new DatosInvalidosException("Las contraseñas nuevas no coinciden.");
        }
        empleadoRepository.cambiarContrasena(vendedor.getId(), nueva);
        establecerClave(vendedor, EmpleadoRepository.hashear(nueva));
    }

    private String obtenerClave(IVendedor v) {
        if (v instanceof Quimico q) return q.getContrasena();
        if (v instanceof Tecnico t) return t.getContrasena();
        if (v instanceof Administrador p) return p.getContrasena();
        return "";
    }

    private void establecerClave(IVendedor v, String nueva) {
        if (v instanceof Quimico q) q.setContrasena(nueva);
        else if (v instanceof Tecnico t) t.setContrasena(nueva);
        else if (v instanceof Administrador p) p.setContrasena(nueva);
    }
}