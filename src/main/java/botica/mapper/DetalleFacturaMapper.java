package botica.mapper;

import botica.util.Dinero;
import botica.model.venta.DetalleFactura;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DetalleFacturaMapper {
    public static DetalleFactura mapear(ResultSet rs) throws SQLException {
        return new DetalleFactura(
                rs.getInt("id_detalle_factura"),
                rs.getString("descripcion"),
                rs.getInt("cantidad"),
                Dinero.de(rs.getBigDecimal("precio_unitario")).aDouble());
    }
}