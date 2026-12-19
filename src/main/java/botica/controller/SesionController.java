// SesionController.java
package botica.controller;

import botica.model.contrato.IVendedor;
import botica.model.persona.Quimico;
import botica.service.EmpleadoService;

public class SesionController {
    private final EmpleadoService empleadoService;
    private IVendedor usuarioActual;

    public SesionController(EmpleadoService empleadoService) {
        this.empleadoService = empleadoService;
    }

    public IVendedor iniciarSesion(String usuario, String contrasena) {
        usuarioActual = empleadoService.iniciarSesion(usuario, contrasena);
        return usuarioActual;
    }

    public void cerrarSesion() {
        usuarioActual = null;
    }

    public boolean haySesion() {
        return usuarioActual != null;
    }

    public IVendedor getUsuarioActual() {
        return usuarioActual;
    }

    public Quimico autorizarQuimico(String usuario, String contrasena) {
        return empleadoService.autorizarQuimico(usuario, contrasena);
    }

    public void actualizarPerfil(String nombre, String apellido, String correo, String telefono) {
        if (usuarioActual != null) {
            empleadoService.actualizarPerfil(usuarioActual, nombre, apellido, correo, telefono);
        }
    }

    public void cambiarContrasena(String actual, String nueva, String repetir) {
        if (usuarioActual != null) {
            empleadoService.cambiarContrasena(usuarioActual, actual, nueva, repetir);
        }
    }

    public boolean tienePin() {
        return usuarioActual == null || empleadoService.tienePin(usuarioActual);
    }

    public void cambiarPin(String claveActual, String nuevoPin, String repetir) {
        if (usuarioActual != null) {
            empleadoService.cambiarPin(usuarioActual, claveActual, nuevoPin, repetir);
        }
    }
}
