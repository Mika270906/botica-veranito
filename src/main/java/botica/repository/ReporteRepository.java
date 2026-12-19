package botica.repository;

import botica.exception.AccesoDatosException;
import botica.mapper.ReporteMapper;
import botica.model.reporte.LineaReposicion;
import botica.model.reporte.LineaVencimiento;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ReporteRepository {

    // Lotes con stock que ya vencieron o vencen dentro de los proximos dias indicados
    public List<LineaVencimiento> listarVencimientos(int diasAnticipacion) {
        String sql = "SELECT m.nombre, d.nro_lote, d.fecha_vencimiento, d.stock_actual, "
                   + "DATEDIFF(d.fecha_vencimiento, CURDATE()) AS dias_restantes "
                   + "FROM detalle_medicamento d "
                   + "JOIN medicamento m ON m.id_medicamento = d.id_medicamento "
                   + "WHERE d.stock_actual > 0 "
                   + "AND d.fecha_vencimiento <= DATE_ADD(CURDATE(), INTERVAL ? DAY) "
                   + "ORDER BY d.fecha_vencimiento";
        List<LineaVencimiento> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, diasAnticipacion);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(ReporteMapper.mapearVencimiento(rs));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo consultar los vencimientos", e);
        }
        return lista;
    }

    // Medicamentos cuyo stock vigente (sin lotes vencidos) llego al minimo o menos
    public List<LineaReposicion> listarStockMinimo() {
        String sql = "SELECT m.nombre, m.stock_minimo, "
                   + "COALESCE(SUM(d.stock_actual), 0) AS stock_total "
                   + "FROM medicamento m "
                   + "LEFT JOIN detalle_medicamento d ON d.id_medicamento = m.id_medicamento "
                   + "AND d.fecha_vencimiento >= CURDATE() "
                   + "GROUP BY m.id_medicamento, m.nombre, m.stock_minimo "
                   + "HAVING COALESCE(SUM(d.stock_actual), 0) <= m.stock_minimo "
                   + "ORDER BY stock_total, m.nombre";
        List<LineaReposicion> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(ReporteMapper.mapearReposicion(rs));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo consultar el stock minimo", e);
        }
        return lista;
    }
}