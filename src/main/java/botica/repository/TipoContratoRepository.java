package botica.repository;

import botica.exception.AccesoDatosException;
import botica.mapper.TipoContratoMapper;
import botica.model.catalogo.TipoContrato;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class TipoContratoRepository {

    public TipoContrato buscarPorId(int id) {
        String sql = "SELECT * FROM tipo_contrato WHERE id_tipo_contrato = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return TipoContratoMapper.mapear(rs);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar el tipo de contrato", e);
        }
    }
}