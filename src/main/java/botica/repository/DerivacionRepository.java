package botica.repository;

import botica.exception.AccesoDatosException;
import botica.model.reporte.QuimicoTurno;
import botica.model.reporte.VentaDerivada;
import botica.util.Conexion;
import botica.util.Dinero;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ventas de controlados derivadas al Químico de turno. Usa las vistas v_ventas_derivadas y
 * v_quimicos_en_turno; la derivación se guarda en las tablas venta y detalle_venta.
 */
public class DerivacionRepository {

    /** Un lote y la cantidad que se toma de él (todavía sin descontar stock). */
    public record LineaLote(int idLote, int cantidad, double precioUnitario) {
    }

    public List<QuimicoTurno> listarQuimicosEnTurno() {
        String sql = "SELECT id_empleado, quimico, hora_entrada FROM v_quimicos_en_turno ORDER BY hora_entrada";
        List<QuimicoTurno> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Time t = rs.getTime("hora_entrada");
                lista.add(new QuimicoTurno(rs.getInt("id_empleado"), rs.getString("quimico"),
                        t == null ? null : t.toLocalTime()));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo saber qué Químico está de turno", e);
        }
        return lista;
    }

    /** Guarda la venta derivada como Pendiente, con sus lotes. Devuelve el id de la venta. */
    public int crear(int idEmpleado, int idCliente, List<LineaLote> lineas) {
        String sqlVenta = "INSERT INTO venta (fecha, total, estado, id_empleado, id_cliente) VALUES (?, ?, 'Pendiente', ?, ?)";
        String sqlDetalle = "INSERT INTO detalle_venta (cantidad, precio_unitario, subtotal, id_venta, "
                          + "id_detalle_medicamento) VALUES (?, ?, ?, ?, ?)";
        Dinero total = Dinero.CERO;
        for (LineaLote l : lineas) {
            total = total.sumar(Dinero.de(l.precioUnitario()).multiplicar(l.cantidad()));
        }
        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try {
                int idVenta;
                try (PreparedStatement ps = con.prepareStatement(sqlVenta, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
                    ps.setBigDecimal(2, total.aBigDecimal());
                    ps.setInt(3, idEmpleado);
                    ps.setInt(4, idCliente);
                    ps.executeUpdate();
                    try (ResultSet k = ps.getGeneratedKeys()) {
                        k.next();
                        idVenta = k.getInt(1);
                    }
                }
                try (PreparedStatement ps = con.prepareStatement(sqlDetalle)) {
                    for (LineaLote l : lineas) {
                        ps.setInt(1, l.cantidad());
                        ps.setBigDecimal(2, Dinero.de(l.precioUnitario()).aBigDecimal());
                        ps.setBigDecimal(3, Dinero.de(l.precioUnitario()).multiplicar(l.cantidad()).aBigDecimal());
                        ps.setInt(4, idVenta);
                        ps.setInt(5, l.idLote());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }
                con.commit();
                return idVenta;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo derivar la venta al Químico", e);
        }
    }

    /** Derivaciones que esperan al Químico (aún sin receta), de la más antigua a la más reciente. */
    public List<VentaDerivada> listarEsperandoQuimico() {
        return listar("WHERE estado = 'Pendiente' AND id_receta IS NULL", null, "fecha ASC");
    }

    /** Derivaciones que el Químico ya autorizó y que esperan ser cobradas en su caja. */
    public List<VentaDerivada> listarAutorizadas() {
        return listar("WHERE estado = 'Pendiente' AND id_receta IS NOT NULL", null, "fecha ASC");
    }

    /** Ventas controladas ya cobradas o rechazadas, de la más reciente a la más antigua. */
    public List<VentaDerivada> listarHistorial() {
        return listar("WHERE estado IN ('Validada','Rechazada')", null, "fecha DESC");
    }

    /** Derivaciones de un empleado (esperando, autorizadas y las rechazadas de los últimos 7 días). */
    public List<VentaDerivada> listarDeEmpleado(int idEmpleado) {
        return listar("WHERE id_empleado = ? AND (estado = 'Pendiente' "
                + "OR (estado = 'Rechazada' AND fecha >= DATE_SUB(NOW(), INTERVAL 7 DAY)))", idEmpleado, "fecha DESC");
    }

    public VentaDerivada buscar(int idVenta) {
        List<VentaDerivada> l = listar("WHERE id_venta = ?", idVenta, "fecha");
        return l.isEmpty() ? null : l.get(0);
    }

    private List<VentaDerivada> listar(String where, Integer parametro, String orden) {
        String sql = "SELECT * FROM v_ventas_derivadas " + where + " ORDER BY " + orden + ", id_venta";
        Map<Integer, VentaDerivada> ventas = new LinkedHashMap<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (parametro != null) {
                ps.setInt(1, parametro);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int id = rs.getInt("id_venta");
                    VentaDerivada v = ventas.get(id);
                    if (v == null) {
                        v = new VentaDerivada(id, rs.getTimestamp("fecha").toLocalDateTime(), rs.getString("estado"),
                                rs.getInt("id_empleado"), rs.getString("derivada_por"), rs.getString("cargo_derivador"),
                                rs.getInt("id_cliente"), rs.getString("cliente"), rs.getString("documento_cliente"),
                                rs.getInt("id_receta"), new ArrayList<>());
                        ventas.put(id, v);
                    }
                    agregarLinea(v.lineas(), rs.getInt("id_medicamento"), rs.getString("medicamento"),
                            rs.getString("concentracion"), rs.getInt("cantidad"),
                            Dinero.de(rs.getBigDecimal("precio_unitario")).aDouble());
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron leer las ventas derivadas", e);
        }
        return new ArrayList<>(ventas.values());
    }

    // Un mismo medicamento puede venir de dos lotes: se muestra en una sola línea
    private static void agregarLinea(List<VentaDerivada.Linea> lineas, int idMed, String nombre, String conc,
                                     int cantidad, double precio) {
        for (int i = 0; i < lineas.size(); i++) {
            VentaDerivada.Linea l = lineas.get(i);
            if (l.idMedicamento() == idMed) {
                lineas.set(i, new VentaDerivada.Linea(idMed, nombre, conc, l.cantidad() + cantidad, precio));
                return;
            }
        }
        lineas.add(new VentaDerivada.Linea(idMed, nombre, conc, cantidad, precio));
    }

    /** El Químico validó la receta: la venta queda autorizada para cobrarse. */
    public boolean autorizar(int idVenta, int idReceta) {
        return actualizar("UPDATE venta SET id_receta = ? WHERE id_venta = ? AND estado = 'Pendiente' "
                + "AND id_receta IS NULL", idReceta, idVenta);
    }

    /** El Químico rechazó la receta. */
    public boolean rechazar(int idVenta) {
        return actualizar("UPDATE venta SET estado = 'Rechazada' WHERE id_venta = ? AND estado = 'Pendiente' "
                + "AND id_receta IS NULL", idVenta, null);
    }

    private boolean actualizar(String sql, int a, Integer b) {
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, a);
            if (b != null) {
                ps.setInt(2, b);
            }
            return ps.executeUpdate() == 1;
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo actualizar la venta derivada", e);
        }
    }

    /**
     * Borra una derivación que ya no hace falta: se canceló, se quitó de la lista o ya se cobró
     * (al cobrarla se guarda como una venta nueva y validada). Solo borra ventas sin pagos.
     */
    public void eliminar(int idVenta) {
        String sinPagos = " AND NOT EXISTS (SELECT 1 FROM pago p WHERE p.id_venta = ?)";
        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement(
                        "DELETE FROM detalle_venta WHERE id_venta = ?" + sinPagos)) {
                    ps.setInt(1, idVenta);
                    ps.setInt(2, idVenta);
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement(
                        "DELETE FROM venta WHERE id_venta = ? AND estado IN ('Pendiente', 'Rechazada')" + sinPagos)) {
                    ps.setInt(1, idVenta);
                    ps.setInt(2, idVenta);
                    ps.executeUpdate();
                }
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo quitar la venta derivada", e);
        }
    }
}
