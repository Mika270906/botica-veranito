package botica.mapper;

import botica.util.Dinero;
import botica.model.venta.MetodoPago;
import botica.model.venta.Pago;
import botica.tipo.EstadoPago;
import java.sql.ResultSet;
import java.sql.SQLException;

public class PagoMapper {
    public static Pago mapear(ResultSet rs, MetodoPago metodoPago) throws SQLException {
        return new Pago(
                rs.getInt("id_pago"),
                Dinero.de(rs.getBigDecimal("monto")).aDouble(),
                EstadoPago.desdeTexto(rs.getString("estado")),
                rs.getString("referencia_pos"),
                rs.getTimestamp("fecha").toLocalDateTime(),
                metodoPago);
    }
}