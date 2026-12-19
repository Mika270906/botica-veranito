package botica.mapper;

import botica.model.catalogo.TipoDocumento;
import botica.model.persona.Cliente;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ClienteMapper {
    public static Cliente mapear(ResultSet rs, TipoDocumento tipoDocumento) throws SQLException {
        return new Cliente(
                rs.getInt("id_cliente"),
                rs.getString("nombre"),
                rs.getString("apellido"),
                tipoDocumento,
                rs.getString("nro_documento"),
                rs.getString("telefono"),
                rs.getString("direccion"));
    }
}