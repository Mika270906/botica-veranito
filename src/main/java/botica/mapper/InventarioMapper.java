package botica.mapper;

import botica.model.catalogo.LoteResumen;
import botica.model.catalogo.ProductoBasico;
import botica.model.receta.RecetaRetenida;
import java.sql.ResultSet;
import java.sql.SQLException;

public class InventarioMapper {

    public static LoteResumen mapearLote(ResultSet rs) throws SQLException {
        return new LoteResumen(
                rs.getInt("id_detalle_medicamento"),
                rs.getInt("id_medicamento"),
                rs.getString("medicamento"),
                rs.getString("nro_lote"),
                rs.getDate("fecha_vencimiento").toLocalDate(),
                rs.getInt("stock_actual"),
                rs.getInt("stock_cuarentena")
        );
    }

    public static ProductoBasico mapearProducto(ResultSet rs) throws SQLException {
        return new ProductoBasico(
                rs.getInt("id_medicamento"),
                rs.getString("codigo_barras"),
                rs.getString("nombre"),
                rs.getString("presentacion"),
                rs.getString("concentracion")
        );
    }

    public static RecetaRetenida mapearRecetaRetenida(ResultSet rs) throws SQLException {
        String medico = rs.getString("nombre_medico");
        String cmp = rs.getString("nro_colegiatura_medico");
        return new RecetaRetenida(
                rs.getInt("id_receta"),
                rs.getDate("fecha_emision").toLocalDate(),
                medico == null ? "No registrado" : medico,
                cmp == null ? "-" : cmp,
                rs.getString("cliente").trim(),
                rs.getString("nro_documento"),
                estadoDeReceta(rs.getString("estado_venta"))
        );
    }

    // El estado de la receta se calcula con la ultima venta que la uso
    private static String estadoDeReceta(String estadoVenta) {
        if (estadoVenta == null) {
            return "Registrada, sin venta";
        }
        switch (estadoVenta) {
            case "Validada":
                return "Retenida";
            case "Pendiente":
                return "En proceso";
            default:
                return "Devuelta al cliente";
        }
    }
}