package botica.mapper;

import botica.model.catalogo.Medicamento;
import botica.model.receta.DetalleReceta;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DetalleRecetaMapper {
    public static DetalleReceta mapear(ResultSet rs, Medicamento medicamento) throws SQLException {
        return new DetalleReceta(
                rs.getInt("id_detalle_receta"),
                rs.getInt("cantidad"),
                rs.getString("indicaciones"),
                medicamento);
    }
}