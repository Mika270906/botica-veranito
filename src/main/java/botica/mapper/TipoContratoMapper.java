package botica.mapper;

import botica.model.catalogo.TipoContrato;
import java.sql.ResultSet;
import java.sql.SQLException;

public class TipoContratoMapper {
    public static TipoContrato mapear(ResultSet rs) throws SQLException {
        return new TipoContrato(
                rs.getInt("id_tipo_contrato"),
                rs.getString("modalidad"),
                rs.getString("tiempo"),
                rs.getString("plazo"));
    }
}