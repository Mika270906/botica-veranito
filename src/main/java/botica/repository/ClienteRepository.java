package botica.repository;

import botica.exception.AccesoDatosException;
import botica.mapper.ClienteMapper;
import botica.model.catalogo.TipoDocumento;
import botica.model.persona.Cliente;
import botica.model.reporte.ClientePuntos;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class ClienteRepository {
    private TipoDocumentoRepository tipoDocumentoRepository = new TipoDocumentoRepository();

    public Cliente buscarPorId(int id) {
        String sql = "SELECT * FROM cliente WHERE id_cliente = ?";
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
            throw new AccesoDatosException("Error al buscar el cliente", e);
        }
    }

    public Cliente buscarPorDocumento(int idTipoDocumento, String nroDocumento) {
        String sql = "SELECT * FROM cliente WHERE id_tipo_documento = ? AND nro_documento = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idTipoDocumento);
            ps.setString(2, nroDocumento);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return armar(rs);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar el cliente por documento", e);
        }
    }

    public void guardar(Cliente cliente) {
        String sql = "INSERT INTO cliente (id_tipo_documento, nro_documento, nombre, apellido, telefono, direccion) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, cliente.getTipoDocumento().getIdTipoDocumento());
            ps.setString(2, cliente.getNroDocumento());
            ps.setString(3, cliente.getNombre());
            ps.setString(4, cliente.getApellido());
            ps.setString(5, cliente.getTelefono());
            ps.setString(6, cliente.getDireccion());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    cliente.setId(keys.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al guardar el cliente", e);
        }
    }

    // Clientes y puntos: búsqueda por nombre, apellido, teléfono o documento (vacío = todos)
    public List<ClientePuntos> listarConPuntos(String texto) {
        String sql = "SELECT c.*, COALESCE(FLOOR(SUM(CASE WHEN v.estado = 'Validada' THEN v.total ELSE 0 END)), 0) AS puntos_cliente "
                + "FROM cliente c "
                + "LEFT JOIN venta v ON v.id_cliente = c.id_cliente "
                + "WHERE (? = '' OR c.nombre LIKE ? OR c.apellido LIKE ? OR c.telefono LIKE ? OR c.nro_documento LIKE ?) "
                + "GROUP BY c.id_cliente "
                + "ORDER BY puntos_cliente DESC, c.nombre";
        List<ClientePuntos> lista = new ArrayList<>();
        String t = texto == null ? "" : texto.trim();
        String patron = "%" + t + "%";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, t);
            for (int i = 2; i <= 5; i++) {
                ps.setString(i, patron);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new ClientePuntos(armar(rs), rs.getInt("puntos_cliente")));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al listar los clientes", e);
        }
        return lista;
    }

    public void actualizar(Cliente cliente) {
        String sql = "UPDATE cliente SET nro_documento = ?, nombre = ?, apellido = ?, telefono = ? WHERE id_cliente = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, cliente.getNroDocumento());
            ps.setString(2, cliente.getNombre());
            ps.setString(3, cliente.getApellido());
            ps.setString(4, cliente.getTelefono());
            ps.setInt(5, cliente.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al actualizar el cliente", e);
        }
    }

    private Cliente armar(ResultSet rs) throws SQLException {
        TipoDocumento tipo = tipoDocumentoRepository.buscarPorId(rs.getInt("id_tipo_documento"));
        return ClienteMapper.mapear(rs, tipo);
    }
}