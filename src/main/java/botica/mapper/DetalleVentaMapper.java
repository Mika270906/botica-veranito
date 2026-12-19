package botica.mapper;

import botica.util.Dinero;
import botica.model.catalogo.DetalleMedicamento;
import botica.model.venta.DetalleVenta;
import java.sql.ResultSet;
import java.sql.SQLException;

public class DetalleVentaMapper {
    public static DetalleVenta mapear(ResultSet rs, DetalleMedicamento lote) throws SQLException {
        return new DetalleVenta(
                rs.getInt("id_detalle_venta"),
                rs.getInt("cantidad"),
                Dinero.de(rs.getBigDecimal("precio_unitario")).aDouble(),
                lote);
    }
}