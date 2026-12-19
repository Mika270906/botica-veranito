package botica.repository;

import botica.exception.AccesoDatosException;
import botica.model.reporte.SolicitudGuardada;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Solicitudes de reposición guardadas en MySQL (tabla solicitud_reposicion). */
public class SolicitudReposicionRepository {

    // Stock vigente de un medicamento: suma de sus lotes que aún no vencieron
    private static final String STOCK_VIGENTE =
            "(SELECT COALESCE(SUM(d.stock_actual), 0) FROM detalle_medicamento d "
          + "WHERE d.id_medicamento = s.id_medicamento AND d.fecha_vencimiento >= CURDATE())";

    /**
     * Pone al día las solicitudes con el stock real, todo en una sola transacción:
     * 1) las "Pedido" cuyo stock ya superó el mínimo pasan a "Recibido";
     * 2) las "Pendiente" cuyo stock ya superó el mínimo pasan a "Cancelado" (ya no hacen falta);
     * 3) se crea una solicitud "Pendiente" por cada medicamento en el mínimo o agotado que no tenga una abierta.
     * Toda solicitud nueva queda a nombre del Administrador activo, que es quien tiene la autoridad para ordenar
     * la reposición, sin importar qué usuario tenía abierta la pantalla. El parámetro idEmpleado ya no se usa.
     * Devuelve cuántas solicitudes nuevas se crearon.
     */
    public int sincronizar(Integer idEmpleado) {
        String recibir = "UPDATE solicitud_reposicion s JOIN medicamento m ON m.id_medicamento = s.id_medicamento "
                       + "SET s.estado = 'Recibido', s.fecha_recepcion = NOW() "
                       + "WHERE s.estado = 'Pedido' AND " + STOCK_VIGENTE + " > m.stock_minimo";
        String cancelar = "UPDATE solicitud_reposicion s JOIN medicamento m ON m.id_medicamento = s.id_medicamento "
                        + "SET s.estado = 'Cancelado' "
                        + "WHERE s.estado = 'Pendiente' AND " + STOCK_VIGENTE + " > m.stock_minimo";
        String candidatos = "SELECT t.id_medicamento, t.stock_total, t.stock_minimo "
                     + "FROM (SELECT m.id_medicamento, m.stock_minimo, COALESCE(SUM(d.stock_actual), 0) AS stock_total "
                     + "      FROM medicamento m LEFT JOIN detalle_medicamento d "
                     + "        ON d.id_medicamento = m.id_medicamento AND d.fecha_vencimiento >= CURDATE() "
                     + "      GROUP BY m.id_medicamento, m.stock_minimo "
                     + "      HAVING COALESCE(SUM(d.stock_actual), 0) <= m.stock_minimo) t "
                     + "WHERE NOT EXISTS (SELECT 1 FROM solicitud_reposicion s "
                     + "WHERE s.id_medicamento = t.id_medicamento AND s.estado IN ('Pendiente', 'Pedido'))";
        String crear = "INSERT INTO solicitud_reposicion "
                     + "(id_medicamento, stock_al_solicitar, stock_minimo, cantidad_sugerida, id_empleado) "
                     + "VALUES (?, ?, ?, ?, (SELECT e.id_empleado FROM empleado e "
                     + " WHERE e.cargo = 'Administrador' AND e.estado = 'Activo' ORDER BY e.id_empleado LIMIT 1))";
        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try (PreparedStatement p1 = con.prepareStatement(recibir);
                 PreparedStatement p2 = con.prepareStatement(cancelar);
                 PreparedStatement p3 = con.prepareStatement(candidatos);
                 PreparedStatement p4 = con.prepareStatement(crear)) {
                p1.executeUpdate();
                p2.executeUpdate();
                int nuevas = 0;
                try (ResultSet rs = p3.executeQuery()) {
                    while (rs.next()) {
                        int stock = rs.getInt("stock_total");
                        int minimo = rs.getInt("stock_minimo");
                        p4.setInt(1, rs.getInt("id_medicamento"));
                        p4.setInt(2, stock);
                        p4.setInt(3, minimo);
                        p4.setInt(4, cantidadSugerida(stock, minimo));
                        p4.addBatch();
                        nuevas++;
                    }
                }
                if (nuevas > 0) {
                    p4.executeBatch();
                }
                con.commit();
                return nuevas;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron actualizar las solicitudes de reposición", e);
        }
    }

    /** Cantidad a pedir para volver al doble del mínimo; nunca menos de 1. */
    public static int cantidadSugerida(int stockActual, int stockMinimo) {
        return Math.max(1, stockMinimo * 2 - Math.max(0, stockActual));
    }

    /** Solicitudes abiertas (Pendiente o Pedido), de la más reciente a la más antigua. */
    public List<SolicitudGuardada> listarAbiertas() {
        String sql = "SELECT s.id_solicitud, s.fecha_solicitud, s.id_medicamento, m.nombre AS medicamento, "
                   + "s.stock_al_solicitar, s.stock_minimo, s.cantidad_sugerida, s.estado, "
                   + "s.fecha_pedido, s.fecha_recepcion, CONCAT(e.nombre, ' ', e.apellido) AS empleado, "
                   + "p.razon_social AS proveedor "
                   + "FROM solicitud_reposicion s "
                   + "JOIN medicamento m ON m.id_medicamento = s.id_medicamento "
                   + "LEFT JOIN empleado e ON e.id_empleado = s.id_empleado "
                   + "LEFT JOIN proveedor p ON p.id_proveedor = s.id_proveedor "
                   + "WHERE s.estado IN ('Pendiente', 'Pedido') "
                   + "ORDER BY s.fecha_solicitud DESC, s.id_solicitud DESC";
        List<SolicitudGuardada> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(new SolicitudGuardada(rs.getInt("id_solicitud"),
                        fecha(rs.getTimestamp("fecha_solicitud")), rs.getInt("id_medicamento"),
                        rs.getString("medicamento"), rs.getInt("stock_al_solicitar"), rs.getInt("stock_minimo"),
                        rs.getInt("cantidad_sugerida"), rs.getString("estado"),
                        fecha(rs.getTimestamp("fecha_pedido")), fecha(rs.getTimestamp("fecha_recepcion")),
                        rs.getString("empleado"), rs.getString("proveedor")));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron leer las solicitudes de reposición", e);
        }
        return lista;
    }

    /** RF17: pasa una solicitud de Pendiente a Pedido, con el proveedor al que se le pidió y cuándo. */
    public boolean marcarPedido(int idSolicitud, int idProveedor) {
        String sql = "UPDATE solicitud_reposicion SET estado = 'Pedido', fecha_pedido = NOW(), id_proveedor = ? "
                   + "WHERE id_solicitud = ? AND estado = 'Pendiente'";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idProveedor);
            ps.setInt(2, idSolicitud);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo marcar la solicitud como pedida", e);
        }
    }

    private static LocalDateTime fecha(Timestamp t) {
        return t == null ? null : t.toLocalDateTime();
    }
}
