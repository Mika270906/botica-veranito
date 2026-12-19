package botica.mapper;

import botica.util.Dinero;
import botica.model.contrato.IVendedor;
import botica.model.venta.Caja;
import botica.tipo.EstadoCaja;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

public class CajaMapper {

    public static Caja mapear(ResultSet rs, IVendedor vendedor) throws SQLException {
        Timestamp cierre = rs.getTimestamp("fecha_cierre");
        LocalDateTime fechaCierre = (cierre == null) ? null : cierre.toLocalDateTime();

        return new Caja(
                rs.getInt("id_caja"),
                vendedor,
                rs.getTimestamp("fecha_apertura").toLocalDateTime(),
                Dinero.de(rs.getBigDecimal("efectivo_inicial")).aDouble(),
                fechaCierre,
                Dinero.de(rs.getBigDecimal("efectivo_declarado")).aDouble(),
                Dinero.de(rs.getBigDecimal("efectivo_esperado")).aDouble(),
                Dinero.de(rs.getBigDecimal("diferencia")).aDouble(),
                rs.getString("observacion"),
                EstadoCaja.desdeTexto(rs.getString("estado"))
        );
    }
}