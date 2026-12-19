package botica.repository;

import botica.exception.AccesoDatosException;
import botica.model.catalogo.Proveedor;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/** Proveedores guardados en la tabla proveedor. */
public class ProveedorRepository {

    public List<Proveedor> listarActivos() {
        // Acepta 'Activo' sin importar mayúsculas (y proveedores sin estado)
        String sql = "SELECT * FROM proveedor WHERE estado IS NULL OR UPPER(TRIM(estado)) = 'ACTIVO' "
                   + "ORDER BY razon_social";
        List<Proveedor> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new Proveedor(rs.getInt("id_proveedor"), rs.getString("razon_social"), rs.getString("ruc"),
                        rs.getString("telefono"), rs.getString("correo"), rs.getString("direccion"),
                        true));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron leer los proveedores", e);
        }
        return lista;
    }

    public int crear(Proveedor p) {
        String sql = "INSERT INTO proveedor (razon_social, ruc, telefono, correo, direccion) VALUES (?, ?, ?, ?, ?)";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.razonSocial());
            ps.setString(2, p.ruc());
            ps.setString(3, p.telefono());
            ps.setString(4, p.correo());
            ps.setString(5, p.direccion());
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                return k.next() ? k.getInt(1) : 0;
            }
        } catch (SQLException e) {
            if (e.getErrorCode() == 1062) {
                throw new AccesoDatosException("Ya existe un proveedor con ese RUC", e);
            }
            throw new AccesoDatosException("No se pudo registrar el proveedor", e);
        }
    }
}
