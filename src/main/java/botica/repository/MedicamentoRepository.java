package botica.repository;

import botica.exception.AccesoDatosException;
import botica.mapper.MedicamentoMapper;
import botica.model.catalogo.Categoria;
import botica.model.catalogo.ItemCatalogo;
import botica.model.catalogo.Medicamento;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MedicamentoRepository {
    private CategoriaRepository categoriaRepository = new CategoriaRepository();

    public Medicamento buscarPorId(int id) {
        String sql = "SELECT * FROM medicamento WHERE id_medicamento = ?";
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
            throw new AccesoDatosException("Error al buscar el medicamento", e);
        }
    }

    // Sirve para la búsqueda y el autocompletado: escribe "para" y salen los que coinciden
    public List<Medicamento> buscarPorTexto(String texto) {
        List<Medicamento> lista = new ArrayList<>();
        String sql = "SELECT * FROM medicamento "
                + "WHERE nombre LIKE ? OR principio_activo LIKE ? "
                + "ORDER BY (nombre LIKE ?) DESC, (nombre LIKE ?) DESC, nombre LIMIT 20";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            String patron = "%" + texto + "%";
            ps.setString(1, patron);
            ps.setString(2, patron);
            ps.setString(3, texto + "%");
            ps.setString(4, patron);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(armar(rs));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar medicamentos", e);
        }
        return lista;
    }

    // Catálogo de Ventas: cada medicamento con su categoría, su foto y el stock de lotes sin vencer.
    // texto vacío = todos; idCategoria 0 = todas las categorías
    public List<ItemCatalogo> listarCatalogo(String texto, int idCategoria) {
        List<ItemCatalogo> lista = new ArrayList<>();
        String sql = "SELECT m.*, c.nombre AS categoria_nombre, "
                + "COALESCE(SUM(CASE WHEN d.fecha_vencimiento > CURDATE() THEN d.stock_actual ELSE 0 END), 0) AS stock "
                + "FROM medicamento m "
                + "JOIN categoria c ON c.id_categoria = m.id_categoria "
                + "LEFT JOIN detalle_medicamento d ON d.id_medicamento = m.id_medicamento "
                + "WHERE (? = '' OR m.nombre LIKE ? OR m.principio_activo LIKE ? OR m.codigo_barras = ?) "
                + "AND (? = 0 OR m.id_categoria = ?) "
                + "GROUP BY m.id_medicamento, c.nombre "
                + "ORDER BY m.nombre";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            String t = texto == null ? "" : texto.trim();
            String patron = "%" + t + "%";
            ps.setString(1, t);
            ps.setString(2, patron);
            ps.setString(3, patron);
            ps.setString(4, t);
            ps.setInt(5, idCategoria);
            ps.setInt(6, idCategoria);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Categoria categoria = new Categoria(rs.getInt("id_categoria"), rs.getString("categoria_nombre"));
                    Medicamento m = MedicamentoMapper.mapear(rs, categoria);
                    String ubicacion = "Lado " + rs.getInt("lado") + " / Estante " + rs.getInt("estante")
                            + " · Nivel " + rs.getInt("nivel");
                    lista.add(new ItemCatalogo(m, rs.getString("url_imagen"), rs.getInt("stock"),
                            rs.getString("marca"), ubicacion));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al cargar el catálogo", e);
        }
        return lista;
    }

    private Medicamento armar(ResultSet rs) throws SQLException {
        Categoria categoria = categoriaRepository.buscarPorId(rs.getInt("id_categoria"));
        return MedicamentoMapper.mapear(rs, categoria);
    }
}