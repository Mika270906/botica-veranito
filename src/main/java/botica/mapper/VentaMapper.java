package botica.mapper;

import botica.util.Dinero;
import botica.model.contrato.IVendedor;
import botica.model.persona.Cliente;
import botica.model.persona.Quimico;
import botica.model.receta.Receta;
import botica.model.venta.MotivoAnulacion;
import botica.model.venta.Venta;
import botica.tipo.EstadoVenta;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;

public class VentaMapper {
    public static Venta mapear(ResultSet rs, IVendedor vendedor, Cliente cliente,
                               Receta receta, MotivoAnulacion motivo,
                               IVendedor solicitante, IVendedor autorizador) throws SQLException {
        Timestamp anulacion = rs.getTimestamp("fecha_anulacion");
        return new Venta(
                rs.getInt("id_venta"),
                rs.getTimestamp("fecha").toLocalDateTime(),
                Dinero.de(rs.getBigDecimal("total")).aDouble(),
                EstadoVenta.desdeTexto(rs.getString("estado")),
                vendedor,
                cliente,
                receta,
                motivo,
                solicitante,
                autorizador,
                anulacion == null ? null : anulacion.toLocalDateTime());
    }
}