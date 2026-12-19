package botica.repository;

import botica.exception.AccesoDatosException;
import botica.mapper.ReporteMapper;
import botica.model.reporte.Sustituto;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class SustitutoRepository {

    // Mismo principio activo y misma concentracion, con stock vigente, del mas barato al mas caro
    public List<Sustituto> buscarPorMedicamento(int idMedicamento) {
        String sql = "SELECT m.id_medicamento, m.nombre, COALESCE(m.marca, '') AS marca, m.presentacion, "
                   + "m.concentracion, m.precio, (o.precio - m.precio) AS ahorro, "
                   + "m.requiere_receta, m.es_controlado, SUM(d.stock_actual) AS stock_total "
                   + "FROM medicamento o "
                   + "JOIN medicamento m ON m.principio_activo = o.principio_activo "
                   + "AND m.concentracion = o.concentracion "
                   + "AND m.id_medicamento <> o.id_medicamento "
                   + "JOIN detalle_medicamento d ON d.id_medicamento = m.id_medicamento "
                   + "AND d.fecha_vencimiento >= CURDATE() AND d.stock_actual > 0 "
                   + "WHERE o.id_medicamento = ? AND o.principio_activo <> 'N/A' "
                   + "GROUP BY m.id_medicamento, m.nombre, m.marca, m.presentacion, m.concentracion, "
                   + "m.precio, o.precio, m.requiere_receta, m.es_controlado "
                   + "ORDER BY m.precio";
        List<Sustituto> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idMedicamento);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(ReporteMapper.mapearSustituto(rs));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron buscar sustitutos", e);
        }
        return lista;
    }
}