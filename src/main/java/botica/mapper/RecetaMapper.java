package botica.mapper;

import botica.model.persona.Cliente;
import botica.model.persona.Quimico;
import botica.model.receta.Receta;
import java.sql.ResultSet;
import java.sql.SQLException;

public class RecetaMapper {
    public static Receta mapear(ResultSet rs, Cliente cliente, Quimico quimico) throws SQLException {
        return new Receta(
                rs.getInt("id_receta"),
                rs.getString("nombre_medico"),
                rs.getString("nro_colegiatura_medico"),
                rs.getDate("fecha_emision").toLocalDate(),
                rs.getBoolean("firma_sello"),
                cliente,
                quimico);
    }
}