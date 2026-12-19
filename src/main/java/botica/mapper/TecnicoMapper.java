// TecnicoMapper.java
package botica.mapper;

import botica.model.catalogo.TipoContrato;
import botica.model.persona.Tecnico;
import java.sql.ResultSet;
import java.sql.SQLException;

public class TecnicoMapper {
    public static Tecnico mapear(ResultSet rs, TipoContrato tipoContrato) throws SQLException {
        Tecnico t = new Tecnico(
                rs.getInt("id_empleado"),
                rs.getString("nombre"),
                rs.getString("apellido"),
                rs.getString("dni"),
                rs.getString("usuario"),
                rs.getString("contrasena"),
                tipoContrato);
        t.setCorreo(rs.getString("correo"));
        t.setTelefono(rs.getString("telefono"));
        return t;
    }
}