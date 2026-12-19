package botica.mapper;

import botica.util.Dinero;
import botica.model.venta.DetalleBoleta;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DetalleBoletaMapper {
    public static DetalleBoleta mapear(ResultSet rs) throws SQLException {
        return new DetalleBoleta(
                rs.getInt("id_detalle_boleta"),
                rs.getString("descripcion"),
                rs.getInt("cantidad"),
                Dinero.de(rs.getBigDecimal("precio_unitario")).aDouble());
    }
}