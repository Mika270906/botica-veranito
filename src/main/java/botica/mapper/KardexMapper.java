package botica.mapper;

import botica.model.reporte.MovimientoKardex;
import botica.tipo.TipoMovimiento;
import java.sql.ResultSet;
import java.sql.SQLException;

public class KardexMapper {

    public static MovimientoKardex mapear(ResultSet rs) throws SQLException {
        int venta = rs.getInt("id_venta");
        Integer idVenta = rs.wasNull() ? null : venta;

        return new MovimientoKardex(
                rs.getInt("id_kardex"),
                rs.getTimestamp("fecha").toLocalDateTime(),
                TipoMovimiento.desdeTexto(rs.getString("tipo_movimiento")),
                rs.getInt("cantidad"),
                rs.getInt("saldo"),
                rs.getInt("id_detalle_medicamento"),
                idVenta,
                rs.getInt("id_empleado")
        );
    }
}