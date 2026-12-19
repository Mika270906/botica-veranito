package botica.mapper;

import botica.util.Dinero;
import botica.model.venta.Boleta;
import java.sql.ResultSet;
import java.sql.SQLException;

public class BoletaMapper {
    public static Boleta mapear(ResultSet rs) throws SQLException {
        return new Boleta(
                rs.getInt("id_boleta"),
                rs.getString("serie"),
                rs.getInt("numero"),
                rs.getTimestamp("fecha_emision").toLocalDateTime(),
                Dinero.de(rs.getBigDecimal("total")).aDouble(),
                rs.getBoolean("anulada"));
    }
}