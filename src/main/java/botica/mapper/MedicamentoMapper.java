package botica.mapper;

import botica.model.catalogo.Categoria;
import botica.model.catalogo.Medicamento;
import java.sql.ResultSet;
import java.sql.SQLException;

public class MedicamentoMapper {
    public static Medicamento mapear(ResultSet rs, Categoria categoria) throws SQLException {
        return new Medicamento(
                rs.getInt("id_medicamento"),
                rs.getString("codigo_barras"),
                rs.getString("nombre"),
                rs.getString("presentacion"),
                rs.getString("concentracion"),
                rs.getString("principio_activo"),
                rs.getDouble("precio"),
                rs.getInt("stock_minimo"),
                rs.getBoolean("requiere_receta"),
                rs.getBoolean("es_controlado"),
                categoria);
    }
}