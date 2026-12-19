package botica.mapper;

import botica.model.reporte.LineaReposicion;
import botica.model.reporte.LineaVencimiento;
import botica.model.reporte.RegistroControl;
import botica.model.reporte.Sustituto;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ReporteMapper {

    public static LineaVencimiento mapearVencimiento(ResultSet rs) throws SQLException {
        return new LineaVencimiento(
                rs.getString("nombre"),
                rs.getString("nro_lote"),
                rs.getDate("fecha_vencimiento").toLocalDate(),
                rs.getInt("stock_actual"),
                rs.getLong("dias_restantes")
        );
    }

    public static LineaReposicion mapearReposicion(ResultSet rs) throws SQLException {
        return new LineaReposicion(
                rs.getString("nombre"),
                rs.getInt("stock_total"),
                rs.getInt("stock_minimo")
        );
    }

    public static Sustituto mapearSustituto(ResultSet rs) throws SQLException {
        return new Sustituto(
                rs.getInt("id_medicamento"),
                rs.getString("nombre"),
                rs.getString("marca"),
                rs.getString("presentacion"),
                rs.getString("concentracion"),
                rs.getDouble("precio"),
                rs.getDouble("ahorro"),
                rs.getInt("stock_total"),
                rs.getBoolean("requiere_receta"),
                rs.getBoolean("es_controlado")
        );
    }

    public static RegistroControl mapearRegistroControl(ResultSet rs) throws SQLException {
        String medico = rs.getString("nombre_medico");
        String cmp = rs.getString("nro_colegiatura_medico");
        String cliente = rs.getString("cliente");
        String documento = rs.getString("nro_documento");
        return new RegistroControl(
                rs.getInt("id_venta"),
                rs.getTimestamp("fecha").toLocalDateTime(),
                rs.getString("estado"),
                rs.getString("medicamento"),
                rs.getInt("cantidad"),
                cliente == null ? "No registrado" : cliente.trim(),
                documento == null ? "-" : documento,
                medico == null ? "No registrado" : medico,
                cmp == null ? "-" : cmp,
                rs.getString("vendedor")
        );
    }
}