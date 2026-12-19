package botica.repository;

import botica.exception.AccesoDatosException;
import botica.mapper.InventarioMapper;
import botica.model.receta.RecetaRetenida;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class RecetaConsultaRepository {

    // Recetas con medicamentos controlados, filtradas por los criterios que no sean null
    public List<RecetaRetenida> buscar(String dni, Integer idReceta, LocalDate fecha) {
        StringBuilder sql = new StringBuilder(
                "SELECT r.id_receta, r.fecha_emision, r.nombre_medico, r.nro_colegiatura_medico, "
              + "CONCAT(c.nombre, ' ', COALESCE(c.apellido, '')) AS cliente, c.nro_documento, "
              + "(SELECT v.estado FROM venta v WHERE v.id_receta = r.id_receta "
              + " ORDER BY v.fecha DESC, v.id_venta DESC LIMIT 1) AS estado_venta "
              + "FROM receta r JOIN cliente c ON c.id_cliente = r.id_cliente "
              + "WHERE EXISTS (SELECT 1 FROM detalle_receta dr "
              + " JOIN medicamento m ON m.id_medicamento = dr.id_medicamento "
              + " WHERE dr.id_receta = r.id_receta AND m.es_controlado = 1) ");
        List<Object> parametros = new ArrayList<>();
        if (dni != null) {
            sql.append("AND c.nro_documento = ? ");
            parametros.add(dni);
        }
        if (idReceta != null) {
            sql.append("AND r.id_receta = ? ");
            parametros.add(idReceta);
        }
        if (fecha != null) {
            sql.append("AND r.fecha_emision = ? ");
            parametros.add(Date.valueOf(fecha));
        }
        sql.append("ORDER BY r.fecha_emision DESC, r.id_receta DESC");

        List<RecetaRetenida> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < parametros.size(); i++) {
                ps.setObject(i + 1, parametros.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(InventarioMapper.mapearRecetaRetenida(rs));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo consultar la receta", e);
        }
        return lista;
    }

    /** Medicamentos de una receta, como texto: "Clonazepam 2 mg x2, ...". */
    public String medicamentosDeReceta(int idReceta) {
        String sql = "SELECT GROUP_CONCAT(CONCAT(m.nombre, ' x', dr.cantidad) SEPARATOR ', ') "
                   + "FROM detalle_receta dr JOIN medicamento m ON m.id_medicamento = dr.id_medicamento "
                   + "WHERE dr.id_receta = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idReceta);
            try (ResultSet rs = ps.executeQuery()) {
                String t = rs.next() ? rs.getString(1) : null;
                return t == null ? "-" : t;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron leer los medicamentos de la receta", e);
        }
    }

    /** Número de la última venta que usó la receta, o 0 si no tiene. */
    public int ventaDeReceta(int idReceta) {
        String sql = "SELECT id_venta FROM venta WHERE id_receta = ? ORDER BY fecha DESC, id_venta DESC LIMIT 1";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idReceta);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo leer la venta de la receta", e);
        }
    }

    // Cuantas ventas validadas usan esta receta (para no usarla dos veces)
    public int contarVentasValidadas(int idReceta) {
        String sql = "SELECT COUNT(*) FROM venta WHERE id_receta = ? AND estado = 'Validada'";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idReceta);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo revisar el uso de la receta", e);
        }
    }
}