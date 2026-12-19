package botica.repository;

import botica.exception.AccesoDatosException;
import botica.mapper.KardexMapper;
import botica.model.reporte.MovimientoKardex;
import botica.tipo.TipoMovimiento;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class KardexRepository {

    // Anota un movimiento usando la conexión de la operación que lo origina.
    // El saldo se toma del stock_actual del lote, así que este método se llama
    // DESPUÉS de actualizar el stock y dentro de la misma transacción.
    public void registrar(Connection con, TipoMovimiento tipo, int cantidad,
                          int idLote, Integer idVenta, int idEmpleado) throws SQLException {
        String sql = "INSERT INTO kardex (fecha, tipo_movimiento, cantidad, saldo, "
                   + "id_detalle_medicamento, id_venta, id_empleado) "
                   + "SELECT NOW(), ?, ?, stock_actual, id_detalle_medicamento, ?, ? "
                   + "FROM detalle_medicamento WHERE id_detalle_medicamento = ?";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, tipo.getEtiqueta());
            ps.setInt(2, cantidad);
            if (idVenta == null) {
                ps.setNull(3, Types.INTEGER);
            } else {
                ps.setInt(3, idVenta);
            }
            ps.setInt(4, idEmpleado);
            ps.setInt(5, idLote);
            ps.executeUpdate();
        }
    }

    // Los movimientos de un lote, del más antiguo al más reciente
    public List<MovimientoKardex> listarPorLote(int idLote) {
        String sql = "SELECT * FROM kardex WHERE id_detalle_medicamento = ? "
                   + "ORDER BY fecha, id_kardex";
        List<MovimientoKardex> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idLote);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(KardexMapper.mapear(rs));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo leer el kardex", e);
        }
        return lista;
    }
}