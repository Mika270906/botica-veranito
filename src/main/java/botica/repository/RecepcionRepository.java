package botica.repository;

import botica.exception.AccesoDatosException;
import botica.model.catalogo.ProductoRecepcion;
import botica.model.reporte.ItemRecepcion;
import botica.model.reporte.RecepcionRegistrada;
import botica.model.reporte.RecepcionResumen;
import botica.tipo.TipoMovimiento;
import botica.util.Conexion;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** RF20: recepción de mercadería con proveedor, comprobante, lote, vencimiento, costo y precio de venta. */
public class RecepcionRepository {

    private final KardexRepository kardexRepository = new KardexRepository();

    /** Busca por código, nombre comercial o principio activo (genérico). */
    public List<ProductoRecepcion> buscarProductos(String texto) {
        String sql = "SELECT id_medicamento, codigo_barras, nombre, concentracion, presentacion, precio, "
                   + "registro_sanitario FROM medicamento "
                   + "WHERE codigo_barras = ? OR nombre LIKE ? OR principio_activo LIKE ? "
                   + "ORDER BY nombre, concentracion LIMIT 30";
        List<ProductoRecepcion> lista = new ArrayList<>();
        String like = "%" + texto.trim() + "%";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, texto.trim());
            ps.setString(2, like);
            ps.setString(3, like);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new ProductoRecepcion(rs.getInt("id_medicamento"), rs.getString("codigo_barras"),
                            rs.getString("nombre"), rs.getString("concentracion"), rs.getString("presentacion"),
                            rs.getBigDecimal("precio").doubleValue(), rs.getString("registro_sanitario")));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo buscar el producto", e);
        }
        return lista;
    }

    /**
     * Guarda el ingreso completo en una sola transacción: cabecera, lotes (nuevos o existentes),
     * Entrada en el kardex, detalle con el costo, y el precio de venta y registro sanitario del producto.
     */
    public int registrar(int idProveedor, String tipoComprobante, String nroComprobante,
                         List<ItemRecepcion> items, int idEmpleado) {
        String cabecera = "INSERT INTO recepcion (id_proveedor, tipo_comprobante, nro_comprobante, id_empleado) "
                        + "VALUES (?, ?, ?, ?)";
        String buscarLote = "SELECT id_detalle_medicamento, fecha_vencimiento FROM detalle_medicamento "
                          + "WHERE id_medicamento = ? AND nro_lote = ?";
        String crearLote = "INSERT INTO detalle_medicamento (nro_lote, fecha_vencimiento, stock_actual, id_medicamento) "
                         + "VALUES (?, ?, ?, ?)";
        String sumarLote = "UPDATE detalle_medicamento SET stock_actual = stock_actual + ? "
                         + "WHERE id_detalle_medicamento = ?";
        String detalle = "INSERT INTO detalle_recepcion (id_recepcion, id_detalle_medicamento, cantidad, precio_costo) "
                       + "VALUES (?, ?, ?, ?)";
        String producto = "UPDATE medicamento SET precio = ?, "
                        + "registro_sanitario = COALESCE(?, registro_sanitario) WHERE id_medicamento = ?";
        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try {
                int idRecepcion;
                try (PreparedStatement ps = con.prepareStatement(cabecera, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, idProveedor);
                    ps.setString(2, tipoComprobante);
                    ps.setString(3, nroComprobante);
                    ps.setInt(4, idEmpleado);
                    ps.executeUpdate();
                    try (ResultSet k = ps.getGeneratedKeys()) {
                        k.next();
                        idRecepcion = k.getInt(1);
                    }
                }
                for (ItemRecepcion it : items) {
                    int idMed = it.producto().idMedicamento();
                    Integer idLote = null;
                    try (PreparedStatement ps = con.prepareStatement(buscarLote)) {
                        ps.setInt(1, idMed);
                        ps.setString(2, it.nroLote());
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) {
                                if (!rs.getDate("fecha_vencimiento").toLocalDate().equals(it.vencimiento())) {
                                    throw new SQLException("El lote " + it.nroLote() + " ya existe con otra fecha de vencimiento");
                                }
                                idLote = rs.getInt("id_detalle_medicamento");
                            }
                        }
                    }
                    if (idLote == null) {
                        try (PreparedStatement ps = con.prepareStatement(crearLote, Statement.RETURN_GENERATED_KEYS)) {
                            ps.setString(1, it.nroLote());
                            ps.setDate(2, Date.valueOf(it.vencimiento()));
                            ps.setInt(3, it.cantidad());
                            ps.setInt(4, idMed);
                            ps.executeUpdate();
                            try (ResultSet k = ps.getGeneratedKeys()) {
                                k.next();
                                idLote = k.getInt(1);
                            }
                        }
                    } else {
                        try (PreparedStatement ps = con.prepareStatement(sumarLote)) {
                            ps.setInt(1, it.cantidad());
                            ps.setInt(2, idLote);
                            ps.executeUpdate();
                        }
                    }
                    kardexRepository.registrar(con, TipoMovimiento.ENTRADA, it.cantidad(), idLote, null, idEmpleado);
                    try (PreparedStatement ps = con.prepareStatement(detalle)) {
                        ps.setInt(1, idRecepcion);
                        ps.setInt(2, idLote);
                        ps.setInt(3, it.cantidad());
                        ps.setBigDecimal(4, BigDecimal.valueOf(it.precioCosto()));
                        ps.executeUpdate();
                    }
                    try (PreparedStatement ps = con.prepareStatement(producto)) {
                        ps.setBigDecimal(1, BigDecimal.valueOf(it.precioVenta()));
                        String rs = it.registroSanitario();
                        ps.setString(2, rs == null || rs.isBlank() ? null : rs.trim());
                        ps.setInt(3, idMed);
                        ps.executeUpdate();
                    }
                }
                con.commit();
                return idRecepcion;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().startsWith("El lote")) {
                throw new AccesoDatosException(e.getMessage(), e);
            }
            if (e.getErrorCode() == 1062) {
                throw new AccesoDatosException("Ese comprobante del proveedor ya fue registrado", e);
            }
            throw new AccesoDatosException("No se pudo registrar la recepción", e);
        }
    }

    /** Últimas líneas recibidas, de la más reciente a la más antigua. */
    public List<RecepcionRegistrada> listarRecientes(int limite) {
        String sql = "SELECT r.fecha, p.razon_social AS proveedor, CONCAT(r.tipo_comprobante, ' ', r.nro_comprobante) AS comprobante, "
                   + "CONCAT(m.nombre, ' ', m.concentracion) AS medicamento, d.nro_lote, d.fecha_vencimiento, "
                   + "dr.cantidad, dr.precio_costo, CONCAT(e.nombre, ' ', e.apellido) AS empleado "
                   + "FROM detalle_recepcion dr JOIN recepcion r ON r.id_recepcion = dr.id_recepcion "
                   + "JOIN proveedor p ON p.id_proveedor = r.id_proveedor "
                   + "JOIN detalle_medicamento d ON d.id_detalle_medicamento = dr.id_detalle_medicamento "
                   + "JOIN medicamento m ON m.id_medicamento = d.id_medicamento "
                   + "JOIN empleado e ON e.id_empleado = r.id_empleado "
                   + "ORDER BY r.fecha DESC, dr.id_detalle_recepcion DESC LIMIT ?";
        List<RecepcionRegistrada> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new RecepcionRegistrada(rs.getTimestamp("fecha").toLocalDateTime(),
                            rs.getString("proveedor"), rs.getString("comprobante"), rs.getString("medicamento"),
                            rs.getString("nro_lote"), rs.getDate("fecha_vencimiento").toLocalDate(),
                            rs.getInt("cantidad"), rs.getBigDecimal("precio_costo").doubleValue(),
                            rs.getString("empleado")));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron leer las recepciones", e);
        }
        return lista;
    }

    /**
     * Ingresos de mercadería de los últimos días, uno por comprobante (no por producto), del más reciente al
     * más antiguo. Es lo que usan las notificaciones: no se guarda nada aparte, se lee de la tabla recepcion.
     */
    public List<RecepcionResumen> listarResumenes(int dias, int limite) {
        String sql = "SELECT r.id_recepcion, r.fecha, p.razon_social AS proveedor, "
                   + "CONCAT(r.tipo_comprobante, ' ', r.nro_comprobante) AS comprobante, "
                   + "COUNT(dr.id_detalle_recepcion) AS productos, COALESCE(SUM(dr.cantidad), 0) AS unidades, "
                   + "CONCAT(e.nombre, ' ', e.apellido) AS empleado "
                   + "FROM recepcion r JOIN proveedor p ON p.id_proveedor = r.id_proveedor "
                   + "JOIN empleado e ON e.id_empleado = r.id_empleado "
                   + "LEFT JOIN detalle_recepcion dr ON dr.id_recepcion = r.id_recepcion "
                   + "WHERE r.fecha >= DATE_SUB(NOW(), INTERVAL ? DAY) "
                   + "GROUP BY r.id_recepcion, r.fecha, p.razon_social, r.tipo_comprobante, r.nro_comprobante, "
                   + "e.nombre, e.apellido "
                   + "ORDER BY r.fecha DESC, r.id_recepcion DESC LIMIT ?";
        List<RecepcionResumen> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, dias);
            ps.setInt(2, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new RecepcionResumen(rs.getInt("id_recepcion"),
                            rs.getTimestamp("fecha").toLocalDateTime(), rs.getString("proveedor"),
                            rs.getString("comprobante"), rs.getInt("productos"), rs.getInt("unidades"),
                            rs.getString("empleado")));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron leer los ingresos recientes", e);
        }
        return lista;
    }

    /** Carga de precios: actualiza el precio de venta por código. Devuelve cuántos se actualizaron. */
    public int actualizarPrecios(Map<String, BigDecimal> preciosPorCodigo) {
        String sql = "UPDATE medicamento SET precio = ? WHERE codigo_barras = ?";
        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                int total = 0;
                for (Map.Entry<String, BigDecimal> e : preciosPorCodigo.entrySet()) {
                    ps.setBigDecimal(1, e.getValue());
                    ps.setString(2, e.getKey());
                    total += ps.executeUpdate();
                }
                con.commit();
                return total;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron actualizar los precios", e);
        }
    }
}
