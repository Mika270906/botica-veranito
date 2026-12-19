package botica.mapper;

import botica.util.Dinero;
import botica.model.venta.Factura;
import java.sql.ResultSet;
import java.sql.SQLException;

public class FacturaMapper {
    public static Factura mapear(ResultSet rs) throws SQLException {
        return new Factura(
                rs.getInt("id_factura"),
                rs.getString("serie"),
                rs.getInt("numero"),
                rs.getTimestamp("fecha_emision").toLocalDateTime(),
                Dinero.de(rs.getBigDecimal("total")).aDouble(),
                rs.getBoolean("anulada"));
    }
}