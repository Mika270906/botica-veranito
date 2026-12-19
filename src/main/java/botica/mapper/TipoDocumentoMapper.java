package botica.mapper;

import botica.model.catalogo.TipoDocumento;
import java.sql.ResultSet;
import java.sql.SQLException;

public class TipoDocumentoMapper {
    public static TipoDocumento mapear(ResultSet rs) throws SQLException {
        return new TipoDocumento(
                rs.getInt("id_tipo_documento"),
                rs.getString("nombre"));
    }
}