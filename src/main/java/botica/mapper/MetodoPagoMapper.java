package botica.mapper;

import botica.model.venta.MetodoPago;
import java.sql.ResultSet;
import java.sql.SQLException;

public class MetodoPagoMapper {
    public static MetodoPago mapear(ResultSet rs) throws SQLException {
        return new MetodoPago(
                rs.getInt("id_metodo_pago"),
                rs.getString("nombre"));
    }
}