package botica.repository;

import botica.exception.AccesoDatosException;
import botica.mapper.CategoriaMapper;
import botica.model.catalogo.Categoria;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class CategoriaRepository {

    public Categoria buscarPorId(int id) {
        String sql = "SELECT * FROM categoria WHERE id_categoria = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return CategoriaMapper.mapear(rs);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar la categoría", e);
        }
    }

    public List<Categoria> listar() {
        List<Categoria> lista = new ArrayList<>();
        String sql = "SELECT * FROM categoria ORDER BY nombre";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(CategoriaMapper.mapear(rs));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al listar las categorías", e);
        }
        return lista;
    }
}
