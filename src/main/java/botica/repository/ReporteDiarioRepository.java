package botica.repository;

import botica.exception.AccesoDatosException;
import botica.model.reporte.ReporteDiario;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/** Reporte diario consolidado de stock (RF16). Se guarda uno por día en la tabla reporte_diario. */
public class ReporteDiarioRepository {

    // Stock vigente por medicamento: solo lotes no vencidos
    private static final String STOCK_POR_MEDICAMENTO =
            "SELECT m.id_medicamento, m.stock_minimo, COALESCE(SUM(d.stock_actual), 0) AS stock "
          + "FROM medicamento m LEFT JOIN detalle_medicamento d "
          + "  ON d.id_medicamento = m.id_medicamento AND d.fecha_vencimiento >= CURDATE() "
          + "GROUP BY m.id_medicamento, m.stock_minimo";

    /** Calcula el consolidado con el stock real y lo guarda (si ya existe el de hoy, lo actualiza). */
    public void generar(Integer idEmpleado) {
        String sql = "INSERT INTO reporte_diario "
                   + "(fecha, generado_en, en_minimo, agotados, vencidos, por_vencer, solicitudes_pendientes, id_empleado) "
                   + "SELECT CURDATE(), NOW(), "
                   + " (SELECT COUNT(*) FROM (" + STOCK_POR_MEDICAMENTO + ") t WHERE t.stock > 0 AND t.stock <= t.stock_minimo), "
                   + " (SELECT COUNT(*) FROM (" + STOCK_POR_MEDICAMENTO + ") t WHERE t.stock = 0), "
                   + " (SELECT COUNT(*) FROM detalle_medicamento WHERE stock_actual > 0 AND fecha_vencimiento < CURDATE()), "
                   + " (SELECT COUNT(*) FROM detalle_medicamento WHERE stock_actual > 0 "
                   + "    AND fecha_vencimiento BETWEEN CURDATE() AND DATE_ADD(CURDATE(), INTERVAL 90 DAY)), "
                   + " (SELECT COUNT(*) FROM solicitud_reposicion WHERE estado = 'Pendiente'), ? "
                   + "ON DUPLICATE KEY UPDATE generado_en = VALUES(generado_en), en_minimo = VALUES(en_minimo), "
                   + " agotados = VALUES(agotados), vencidos = VALUES(vencidos), por_vencer = VALUES(por_vencer), "
                   + " solicitudes_pendientes = VALUES(solicitudes_pendientes), id_empleado = VALUES(id_empleado)";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (idEmpleado == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, idEmpleado);
            }
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo generar el reporte diario", e);
        }
    }

    public boolean existeHoy() {
        String sql = "SELECT 1 FROM reporte_diario WHERE fecha = CURDATE()";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next();
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo leer el reporte diario", e);
        }
    }

    /** Los últimos reportes, del más reciente al más antiguo. */
    public List<ReporteDiario> listar(int limite) {
        String sql = "SELECT * FROM reporte_diario ORDER BY fecha DESC LIMIT ?";
        List<ReporteDiario> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new ReporteDiario(
                            rs.getDate("fecha").toLocalDate(),
                            rs.getTimestamp("generado_en").toLocalDateTime(),
                            rs.getInt("en_minimo"),
                            rs.getInt("agotados"),
                            rs.getInt("vencidos"),
                            rs.getInt("por_vencer"),
                            rs.getInt("solicitudes_pendientes")));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo leer el reporte diario", e);
        }
        return lista;
    }
}
