package botica.repository;

import botica.exception.AccesoDatosException;
import botica.mapper.DetalleMedicamentoMapper;
import botica.model.catalogo.DetalleMedicamento;
import botica.model.catalogo.Medicamento;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class LoteRepository {
    private MedicamentoRepository medicamentoRepository = new MedicamentoRepository();

    public DetalleMedicamento buscarPorId(int id) {
        String sql = "SELECT * FROM detalle_medicamento WHERE id_detalle_medicamento = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Medicamento m = medicamentoRepository.buscarPorId(rs.getInt("id_medicamento"));
                    return DetalleMedicamentoMapper.mapear(rs, m);
                }
                return null;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al buscar el lote", e);
        }
    }

    // FEFO: primero el lote que vence antes. Solo con stock y sin vencer
    public List<DetalleMedicamento> listarDisponibles(int idMedicamento, LocalDate hoy) {
        List<DetalleMedicamento> lista = new ArrayList<>();
        Medicamento m = medicamentoRepository.buscarPorId(idMedicamento);
        String sql = "SELECT * FROM detalle_medicamento "
                + "WHERE id_medicamento = ? AND stock_actual > 0 AND fecha_vencimiento > ? "
                + "ORDER BY fecha_vencimiento";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idMedicamento);
            ps.setDate(2, Date.valueOf(hoy));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(DetalleMedicamentoMapper.mapear(rs, m));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al listar los lotes", e);
        }
        return lista;
    }

    // Overload: con su propia conexión...
    public void actualizarStock(DetalleMedicamento lote) {
        try (Connection con = Conexion.obtener()) {
            actualizarStock(con, lote);
        } catch (SQLException e) {
            throw new AccesoDatosException("Error al actualizar el stock", e);
        }
    }

    // ...o usando una conexión que ya está abierta (para la transacción de la venta)
    public void actualizarStock(Connection con, DetalleMedicamento lote) throws SQLException {
        String sql = "UPDATE detalle_medicamento SET stock_actual = ? WHERE id_detalle_medicamento = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, lote.getStockActual());
            ps.setInt(2, lote.getIdDetalleMedicamento());
            ps.executeUpdate();
        }
    }
}