package botica.mapper;

import botica.model.catalogo.Categoria;
import java.sql.ResultSet;
import java.sql.SQLException;

public class CategoriaMapper {
    public static Categoria mapear(ResultSet rs) throws SQLException {
        return new Categoria(
                rs.getInt("id_categoria"),
                rs.getString("nombre"));
    }
}