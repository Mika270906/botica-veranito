package botica.repository;

import botica.exception.AccesoDatosException;
import botica.mapper.MetodoPagoMapper;
import botica.model.venta.MetodoPago;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MetodoPagoRepository {

    public MetodoPago buscarPorId(int id) {
        String sql = "SELECT * FROM metodo_pago WHERE id_metodo_pago = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return MetodoPagoMapper.mapear(rs);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar el método de pago", e);
        }
    }

    public List<MetodoPago> listar() {
        List<MetodoPago> lista = new ArrayList<>();
        String sql = "SELECT * FROM metodo_pago ORDER BY id_metodo_pago";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(MetodoPagoMapper.mapear(rs));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al listar los métodos de pago", e);
        }
        return lista;
    }
}