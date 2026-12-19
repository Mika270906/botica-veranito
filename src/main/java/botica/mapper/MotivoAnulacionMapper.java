package botica.mapper;

import botica.model.venta.MotivoAnulacion;
import java.sql.ResultSet;
import java.sql.SQLException;

public class MotivoAnulacionMapper {
    public static MotivoAnulacion mapear(ResultSet rs) throws SQLException {
        return new MotivoAnulacion(
                rs.getInt("id_motivo"),
                rs.getString("codigo_sunat"),
                rs.getString("descripcion"));
    }
}