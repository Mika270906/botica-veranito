package botica.repository;

import botica.exception.AccesoDatosException;
import botica.mapper.MotivoAnulacionMapper;
import botica.model.venta.MotivoAnulacion;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MotivoAnulacionRepository {

    public MotivoAnulacion buscarPorId(int id) {
        String sql = "SELECT * FROM motivo_anulacion WHERE id_motivo = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return MotivoAnulacionMapper.mapear(rs);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar el motivo de anulación", e);
        }
    }

    public List<MotivoAnulacion> listar() {
        List<MotivoAnulacion> lista = new ArrayList<>();
        String sql = "SELECT * FROM motivo_anulacion ORDER BY id_motivo";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(MotivoAnulacionMapper.mapear(rs));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al listar los motivos de anulación", e);
        }
        return lista;
    }
}