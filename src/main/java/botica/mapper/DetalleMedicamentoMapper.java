package botica.mapper;

import botica.model.catalogo.DetalleMedicamento;
import botica.model.catalogo.Medicamento;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DetalleMedicamentoMapper {
    public static DetalleMedicamento mapear(ResultSet rs, Medicamento medicamento) throws SQLException {
        return new DetalleMedicamento(
                rs.getInt("id_detalle_medicamento"),
                rs.getString("nro_lote"),
                rs.getDate("fecha_vencimiento").toLocalDate(),
                rs.getInt("stock_actual"),
                medicamento);    
    }
}