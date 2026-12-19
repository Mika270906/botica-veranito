// QuimicoMapper.java
package botica.mapper;

import botica.model.catalogo.TipoContrato;
import botica.model.persona.Quimico;
import java.sql.ResultSet;
import java.sql.SQLException;

public class QuimicoMapper {
    public static Quimico mapear(ResultSet rs, TipoContrato tipoContrato) throws SQLException {
        Quimico q = new Quimico(
                rs.getInt("id_empleado"),
                rs.getString("nombre"),
                rs.getString("apellido"),
                rs.getString("dni"),
                rs.getString("nro_colegiatura"),
                rs.getString("usuario"),
                rs.getString("contrasena"),
                tipoContrato);
        q.setCorreo(rs.getString("correo"));
        q.setTelefono(rs.getString("telefono"));
        return q;
    }
}