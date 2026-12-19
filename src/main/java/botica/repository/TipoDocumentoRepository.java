package botica.repository;

import botica.exception.AccesoDatosException;
import botica.mapper.TipoDocumentoMapper;
import botica.model.catalogo.TipoDocumento;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class TipoDocumentoRepository {

    public TipoDocumento buscarPorId(int id) {
        String sql = "SELECT * FROM tipo_documento WHERE id_tipo_documento = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return TipoDocumentoMapper.mapear(rs);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar el tipo de documento", e);
        }
    }

    public List<TipoDocumento> listar() {
        List<TipoDocumento> lista = new ArrayList<>();
        String sql = "SELECT * FROM tipo_documento ORDER BY id_tipo_documento";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(TipoDocumentoMapper.mapear(rs));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al listar los tipos de documento", e);
        }
        return lista;
    }
}