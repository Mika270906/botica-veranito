package botica.repository;

import botica.exception.AccesoDatosException;
import botica.mapper.ReporteMapper;
import botica.model.reporte.RegistroControl;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class LibroControlRepository {

    // Ventas de medicamentos controlados entre dos fechas (ventas validadas y anuladas)
    public List<RegistroControl> listar(LocalDate desde, LocalDate hasta) {
        String sql = "SELECT v.id_venta, v.fecha, v.estado, m.nombre AS medicamento, dv.cantidad, "
                   + "CONCAT(c.nombre, ' ', COALESCE(c.apellido, '')) AS cliente, c.nro_documento, "
                   + "r.nombre_medico, r.nro_colegiatura_medico, "
                   + "CONCAT(e.nombre, ' ', e.apellido) AS vendedor "
                   + "FROM venta v "
                   + "JOIN detalle_venta dv ON dv.id_venta = v.id_venta "
                   + "JOIN detalle_medicamento d ON d.id_detalle_medicamento = dv.id_detalle_medicamento "
                   + "JOIN medicamento m ON m.id_medicamento = d.id_medicamento "
                   + "JOIN empleado e ON e.id_empleado = v.id_empleado "
                   + "LEFT JOIN cliente c ON c.id_cliente = v.id_cliente "
                   + "LEFT JOIN receta r ON r.id_receta = v.id_receta "
                   + "WHERE m.es_controlado = 1 AND v.estado IN ('Validada', 'Anulada') "
                   + "AND DATE(v.fecha) BETWEEN ? AND ? "
                   + "ORDER BY v.fecha, v.id_venta";
        List<RegistroControl> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(desde));
            ps.setDate(2, Date.valueOf(hasta));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(ReporteMapper.mapearRegistroControl(rs));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo consultar el libro de control", e);
        }
        return lista;
    }

    /** Un movimiento del kardex de un medicamento controlado, con el saldo de SU lote después del movimiento. */
    public record KardexControlado(LocalDateTime fecha, int idLote, int idMedicamento, String medicamento,
                                   String tipo, int cantidad, int saldoLote, String lote, boolean conVenta,
                                   String comprobante, String paciente, String dni, String medico, String cmp,
                                   boolean conReceta, String usuario) {
    }

    /** Todos los movimientos de controlados anteriores a 'hasta', del más antiguo al más reciente. */
    public List<KardexControlado> listarKardexControlados(LocalDateTime hasta) {
        String sql = "SELECT k.fecha, k.tipo_movimiento, k.cantidad, k.saldo, k.id_detalle_medicamento, "
                   + "d.nro_lote, m.id_medicamento, CONCAT(m.nombre, ' ', m.concentracion) AS medicamento, "
                   + "CONCAT(e.nombre, ' ', e.apellido) AS usuario, k.id_venta, v.id_receta, "
                   + "COALESCE(CONCAT(b.serie, '-', LPAD(b.numero, 6, '0')), "
                   + "         CONCAT(f.serie, '-', LPAD(f.numero, 6, '0'))) AS comprobante, "
                   + "TRIM(CONCAT(c.nombre, ' ', COALESCE(c.apellido, ''))) AS paciente, c.nro_documento, "
                   + "r.nombre_medico, r.nro_colegiatura_medico "
                   + "FROM kardex k "
                   + "JOIN detalle_medicamento d ON d.id_detalle_medicamento = k.id_detalle_medicamento "
                   + "JOIN medicamento m ON m.id_medicamento = d.id_medicamento "
                   + "JOIN empleado e ON e.id_empleado = k.id_empleado "
                   + "LEFT JOIN venta v ON v.id_venta = k.id_venta "
                   + "LEFT JOIN boleta b ON b.id_venta = v.id_venta "
                   + "LEFT JOIN factura f ON f.id_venta = v.id_venta "
                   + "LEFT JOIN receta r ON r.id_receta = v.id_receta "
                   + "LEFT JOIN cliente c ON c.id_cliente = COALESCE(v.id_cliente, r.id_cliente) "
                   + "WHERE m.es_controlado = 1 AND k.fecha < ? "
                   + "ORDER BY k.fecha, k.id_kardex";
        List<KardexControlado> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(hasta));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rs.getInt("id_venta");
                    boolean conVenta = !rs.wasNull();
                    rs.getInt("id_receta");
                    boolean conReceta = !rs.wasNull();
                    lista.add(new KardexControlado(
                            rs.getTimestamp("fecha").toLocalDateTime(),
                            rs.getInt("id_detalle_medicamento"),
                            rs.getInt("id_medicamento"),
                            rs.getString("medicamento"),
                            rs.getString("tipo_movimiento"),
                            rs.getInt("cantidad"),
                            rs.getInt("saldo"),
                            rs.getString("nro_lote"),
                            conVenta,
                            rs.getString("comprobante"),
                            rs.getString("paciente"),
                            rs.getString("nro_documento"),
                            rs.getString("nombre_medico"),
                            rs.getString("nro_colegiatura_medico"),
                            conReceta,
                            rs.getString("usuario")));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo leer el kardex de controlados", e);
        }
        return lista;
    }

    /** Medicamentos controlados (id -> nombre con concentración). */
    public Map<Integer, String> listarControlados() {
        String sql = "SELECT id_medicamento, CONCAT(nombre, ' ', concentracion) AS medicamento "
                   + "FROM medicamento WHERE es_controlado = 1 ORDER BY nombre, concentracion";
        Map<Integer, String> mapa = new LinkedHashMap<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                mapa.put(rs.getInt("id_medicamento"), rs.getString("medicamento"));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron leer los medicamentos controlados", e);
        }
        return mapa;
    }

    /** Stock actual de cada controlado (suma de sus lotes, incluidos los vencidos que aún no se dieron de baja). */
    public Map<Integer, Integer> stockActualControlados() {
        String sql = "SELECT m.id_medicamento, COALESCE(SUM(d.stock_actual), 0) AS stock "
                   + "FROM medicamento m LEFT JOIN detalle_medicamento d ON d.id_medicamento = m.id_medicamento "
                   + "WHERE m.es_controlado = 1 GROUP BY m.id_medicamento";
        Map<Integer, Integer> mapa = new LinkedHashMap<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                mapa.put(rs.getInt("id_medicamento"), rs.getInt("stock"));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo leer el stock de controlados", e);
        }
        return mapa;
    }

    /** Lotes de controlados que nunca tuvieron movimiento en el kardex: su stock cuenta desde el inicio. */
    public Map<Integer, Integer> stockSinKardexPorMedicamento() {
        String sql = "SELECT d.id_medicamento, SUM(d.stock_actual) AS stock "
                   + "FROM detalle_medicamento d JOIN medicamento m ON m.id_medicamento = d.id_medicamento "
                   + "WHERE m.es_controlado = 1 AND NOT EXISTS "
                   + "(SELECT 1 FROM kardex k WHERE k.id_detalle_medicamento = d.id_detalle_medicamento) "
                   + "GROUP BY d.id_medicamento";
        Map<Integer, Integer> mapa = new LinkedHashMap<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                mapa.put(rs.getInt("id_medicamento"), rs.getInt("stock"));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo leer el stock de lotes sin kardex", e);
        }
        return mapa;
    }

    /** Guarda un conteo físico (stock del sistema contra lo contado en el anaquel). */
    public void guardarConteo(int idMedicamento, int stockSistema, int stockFisico, String observacion,
                              int idEmpleado) {
        String sql = "INSERT INTO conteo_fisico (id_medicamento, stock_sistema, stock_fisico, diferencia, "
                   + "observacion, id_empleado) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idMedicamento);
            ps.setInt(2, stockSistema);
            ps.setInt(3, stockFisico);
            ps.setInt(4, stockFisico - stockSistema);
            ps.setString(5, observacion == null || observacion.isBlank() ? null : observacion.trim());
            ps.setInt(6, idEmpleado);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo guardar el conteo físico", e);
        }
    }

    /** Últimos conteos físicos, del más reciente al más antiguo. */
    public List<botica.model.reporte.ConteoFisico> listarConteos(int limite) {
        String sql = "SELECT cf.fecha, CONCAT(m.nombre, ' ', m.concentracion) AS medicamento, cf.stock_sistema, "
                   + "cf.stock_fisico, cf.diferencia, cf.observacion, CONCAT(e.nombre, ' ', e.apellido) AS empleado "
                   + "FROM conteo_fisico cf JOIN medicamento m ON m.id_medicamento = cf.id_medicamento "
                   + "JOIN empleado e ON e.id_empleado = cf.id_empleado "
                   + "ORDER BY cf.fecha DESC, cf.id_conteo DESC LIMIT ?";
        List<botica.model.reporte.ConteoFisico> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new botica.model.reporte.ConteoFisico(
                            rs.getTimestamp("fecha").toLocalDateTime(), rs.getString("medicamento"),
                            rs.getInt("stock_sistema"), rs.getInt("stock_fisico"), rs.getInt("diferencia"),
                            rs.getString("observacion"), rs.getString("empleado")));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron leer los conteos físicos", e);
        }
        return lista;
    }
}
