package botica.repository;

import botica.exception.AccesoDatosException;
import botica.exception.DatosInvalidosException;
import botica.mapper.QuimicoMapper;
import botica.mapper.TecnicoMapper;
import botica.model.catalogo.TipoContrato;
import botica.model.contrato.IVendedor;
import botica.model.persona.Administrador;
import botica.model.persona.Quimico;
import botica.util.Conexion;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class EmpleadoRepository {
    private static final String SALT = "HP2026_SALT_";
    private TipoContratoRepository tipoContratoRepository = new TipoContratoRepository();

    public static String hashear(String textoPlano) {
        if (textoPlano == null) {
            return null;
        }
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest((SALT + textoPlano).getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(64);
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algoritmo SHA-256 no disponible", e);
        }
    }

    public IVendedor buscarVendedorPorId(int id) {
        String sql = "SELECT * FROM empleado WHERE id_empleado = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return armar(rs);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar el empleado", e);
        }
    }

    public Quimico buscarQuimicoPorId(int id) {
        IVendedor v = buscarVendedorPorId(id);
        if (v instanceof Quimico) {
            return (Quimico) v;
        }
        return null;
    }

    public IVendedor autenticar(String usuario, String contrasena) {
        String sql = "SELECT * FROM empleado WHERE usuario = ? AND contrasena = ? AND estado = 'Activo'";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, usuario);
            ps.setString(2, hashear(contrasena));
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return armar(rs);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al iniciar sesión", e);
        }
    }

    /** Químicos y Administradores activos: son quienes pueden autorizar una anulación. */
    public java.util.List<IVendedor> listarAutorizadores() {
        String sql = "SELECT * FROM empleado WHERE cargo IN ('Químico Farmacéutico', 'Administrador') "
                   + "AND estado = 'Activo' ORDER BY cargo, apellido, nombre";
        java.util.List<IVendedor> lista = new java.util.ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(armar(rs));
            }
            return lista;
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al listar quién puede autorizar", e);
        }
    }

    /** RF32: comprueba que el PIN sea el de ESA persona (no el de otra). */
    public IVendedor autenticarPin(int idEmpleado, String pin) {
        String sql = "SELECT * FROM empleado WHERE id_empleado = ? AND estado = 'Activo' "
                   + "AND cargo IN ('Químico Farmacéutico', 'Administrador') AND pin_hash = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idEmpleado);
            ps.setString(2, hashear(pin));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? armar(rs) : null;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al validar el PIN", e);
        }
    }

    /** Dice si el empleado ya creó su PIN (pin_hash distinto de NULL). */
    public boolean tienePin(int idEmpleado) {
        String sql = "SELECT pin_hash FROM empleado WHERE id_empleado = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idEmpleado);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getString(1) != null;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al consultar el PIN", e);
        }
    }

    public void cambiarPin(int idEmpleado, String nuevoPin) {
        String sql = "UPDATE empleado SET pin_hash = ? WHERE id_empleado = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, hashear(nuevoPin));
            ps.setInt(2, idEmpleado);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al actualizar el PIN", e);
        }
    }

    public void actualizarPerfil(int idEmpleado, String nombre, String apellido, String correo, String telefono) {
        String sql = "UPDATE empleado SET nombre = ?, apellido = ?, correo = ?, telefono = ? WHERE id_empleado = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, nombre);
            ps.setString(2, apellido);
            ps.setString(3, correo == null || correo.isBlank() ? null : correo.trim());
            ps.setString(4, telefono == null || telefono.isBlank() ? null : telefono.trim());
            ps.setInt(5, idEmpleado);
            ps.executeUpdate();
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new DatosInvalidosException("Ese correo ya está registrado por otro empleado.");
            }
            throw new AccesoDatosException("Error al actualizar el perfil", e);
        }
    }

    public void cambiarContrasena(int idEmpleado, String nuevaContrasena) {
        String sql = "UPDATE empleado SET contrasena = ?, debe_cambiar_clave = 0 WHERE id_empleado = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, hashear(nuevaContrasena));
            ps.setInt(2, idEmpleado);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al actualizar la contraseña", e);
        }
    }

    private IVendedor armar(ResultSet rs) throws SQLException {
        TipoContrato contrato = tipoContratoRepository.buscarPorId(rs.getInt("id_tipo_contrato"));
        String cargo = rs.getString("cargo");
        if (cargo.startsWith("Qu")) {
            return QuimicoMapper.mapear(rs, contrato);
        }
        if (cargo.equals("Administrador")) {
            Administrador p = new Administrador(
                    rs.getInt("id_empleado"),
                    rs.getString("nombre"),
                    rs.getString("apellido"),
                    rs.getString("dni"),
                    rs.getString("usuario"),
                    rs.getString("contrasena"),
                    contrato);
            p.setCorreo(rs.getString("correo"));
            p.setTelefono(rs.getString("telefono"));
            return p;
        }
        return TecnicoMapper.mapear(rs, contrato);
    }
}