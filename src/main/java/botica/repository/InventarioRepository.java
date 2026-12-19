package botica.repository;

import botica.exception.AccesoDatosException;
import botica.mapper.InventarioMapper;
import botica.model.catalogo.LoteResumen;
import botica.model.catalogo.ProductoBasico;
import botica.tipo.TipoMovimiento;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class InventarioRepository {

    private KardexRepository kardexRepository = new KardexRepository();

    private static final String SQL_LOTE =
            "SELECT d.id_detalle_medicamento, d.id_medicamento, m.nombre AS medicamento, "
          + "d.nro_lote, d.fecha_vencimiento, d.stock_actual, d.stock_cuarentena "
          + "FROM detalle_medicamento d "
          + "JOIN medicamento m ON m.id_medicamento = d.id_medicamento ";

    public List<LoteResumen> listarLotes(int idMedicamento) {
        String sql = SQL_LOTE + "WHERE d.id_medicamento = ? ORDER BY d.fecha_vencimiento";
        List<LoteResumen> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idMedicamento);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(InventarioMapper.mapearLote(rs));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron listar los lotes", e);
        }
        return lista;
    }

    /** Unidades que están en cuarentena y la fecha de la última baja de ese lote. */
    public record LoteCuarentena(int idLote, String medicamento, String nroLote, int cantidad,
                                 java.time.LocalDateTime fechaBaja) {
    }

    /** Lotes con stock de venta, para elegir cuál dar de baja. */
    public List<LoteResumen> listarLotesConStock() {
        String sql = SQL_LOTE + "WHERE d.stock_actual > 0 ORDER BY m.nombre, d.fecha_vencimiento";
        List<LoteResumen> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                lista.add(InventarioMapper.mapearLote(rs));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron listar los lotes", e);
        }
        return lista;
    }

    /** Lotes con stock que aún no vencieron y vencen dentro de los próximos días indicados. */
    public List<LoteResumen> listarLotesPorVencer(int dias) {
        String sql = SQL_LOTE + "WHERE d.stock_actual > 0 AND d.fecha_vencimiento >= CURDATE() "
                   + "AND d.fecha_vencimiento <= DATE_ADD(CURDATE(), INTERVAL ? DAY) "
                   + "ORDER BY d.fecha_vencimiento, m.nombre";
        List<LoteResumen> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, dias);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(InventarioMapper.mapearLote(rs));
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron listar los lotes por vencer", e);
        }
        return lista;
    }

    public List<LoteCuarentena> listarEnCuarentena() {
        String sql = "SELECT d.id_detalle_medicamento, m.nombre, d.nro_lote, d.stock_cuarentena, "
                   + "(SELECT MAX(k.fecha) FROM kardex k WHERE k.id_detalle_medicamento = d.id_detalle_medicamento "
                   + " AND k.tipo_movimiento = 'Baja') AS fecha_baja "
                   + "FROM detalle_medicamento d JOIN medicamento m ON m.id_medicamento = d.id_medicamento "
                   + "WHERE d.stock_cuarentena > 0 ORDER BY fecha_baja DESC, m.nombre";
        List<LoteCuarentena> lista = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                java.sql.Timestamp t = rs.getTimestamp("fecha_baja");
                lista.add(new LoteCuarentena(rs.getInt("id_detalle_medicamento"), rs.getString("nombre"),
                        rs.getString("nro_lote"), rs.getInt("stock_cuarentena"),
                        t == null ? null : t.toLocalDateTime()));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo leer la cuarentena", e);
        }
        return lista;
    }

    /** Últimas bajas del kardex: fecha, movimiento, medicamento, lote y cantidad (ya como texto). */
    public List<String[]> ultimasBajas(int limite) {
        String sql = "SELECT k.fecha, k.tipo_movimiento, m.nombre, d.nro_lote, k.cantidad "
                   + "FROM kardex k JOIN detalle_medicamento d ON d.id_detalle_medicamento = k.id_detalle_medicamento "
                   + "JOIN medicamento m ON m.id_medicamento = d.id_medicamento "
                   + "WHERE k.tipo_movimiento = 'Baja' ORDER BY k.fecha DESC, k.id_kardex DESC LIMIT ?";
        List<String[]> lista = new ArrayList<>();
        java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, limite);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    lista.add(new String[]{rs.getTimestamp("fecha").toLocalDateTime().format(fmt),
                        rs.getString("tipo_movimiento"), rs.getString("nombre"), rs.getString("nro_lote"),
                        String.valueOf(rs.getInt("cantidad"))});
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo leer el kardex", e);
        }
        return lista;
    }

    public LoteResumen buscarLote(int idLote) {
        String sql = SQL_LOTE + "WHERE d.id_detalle_medicamento = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idLote);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? InventarioMapper.mapearLote(rs) : null;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo buscar el lote", e);
        }
    }

    // Overload: buscar por medicamento y numero de lote
    public LoteResumen buscarLote(int idMedicamento, String nroLote) {
        String sql = SQL_LOTE + "WHERE d.id_medicamento = ? AND d.nro_lote = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idMedicamento);
            ps.setString(2, nroLote);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? InventarioMapper.mapearLote(rs) : null;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo buscar el lote", e);
        }
    }

    // Pasa unidades del stock de venta a cuarentena y lo anota en el kardex como Baja.
    // Devuelve false si no alcanza el stock
    public boolean enviarACuarentena(int idLote, int cantidad, int idEmpleado) {
        String sql = "UPDATE detalle_medicamento "
                   + "SET stock_actual = stock_actual - ?, stock_cuarentena = stock_cuarentena + ? "
                   + "WHERE id_detalle_medicamento = ? AND stock_actual >= ?";
        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try {
                int filas;
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, cantidad);
                    ps.setInt(2, cantidad);
                    ps.setInt(3, idLote);
                    ps.setInt(4, cantidad);
                    filas = ps.executeUpdate();
                }
                if (filas == 0) {
                    con.rollback();
                    return false;
                }
                kardexRepository.registrar(con, TipoMovimiento.BAJA, cantidad, idLote, null, idEmpleado);
                con.commit();
                return true;
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo enviar a cuarentena", e);
        }
    }

    // Saca unidades de cuarentena (destruccion o devolucion). Devuelve false si no alcanza
    public boolean registrarDestinoFinal(int idLote, int cantidad) {
        String sql = "UPDATE detalle_medicamento SET stock_cuarentena = stock_cuarentena - ? "
                   + "WHERE id_detalle_medicamento = ? AND stock_cuarentena >= ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, cantidad);
            ps.setInt(2, idLote);
            ps.setInt(3, cantidad);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo registrar el destino final", e);
        }
    }

    public ProductoBasico buscarProductoPorCodigo(String codigoBarras) {
        String sql = "SELECT id_medicamento, codigo_barras, nombre, presentacion, concentracion "
                   + "FROM medicamento WHERE codigo_barras = ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, codigoBarras);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? InventarioMapper.mapearProducto(rs) : null;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo buscar el producto", e);
        }
    }

    public int crearProducto(ProductoBasico p) {
        String sql = "INSERT INTO medicamento (codigo_barras, nombre, presentacion, concentracion, "
                   + "principio_activo, precio, stock_minimo, requiere_receta, es_controlado, id_categoria) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getCodigoBarras());
            ps.setString(2, p.getNombre());
            ps.setString(3, p.getPresentacion());
            ps.setString(4, p.getConcentracion());
            ps.setString(5, p.getPrincipioActivo());
            ps.setDouble(6, p.getPrecio());
            ps.setInt(7, p.getStockMinimo());
            ps.setBoolean(8, p.isRequiereReceta());
            ps.setBoolean(9, p.isEsControlado());
            ps.setInt(10, p.getIdCategoria());
            ps.executeUpdate();
            try (ResultSet claves = ps.getGeneratedKeys()) {
                return claves.next() ? claves.getInt(1) : 0;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo registrar el producto nuevo", e);
        }
    }

    // Lote nuevo: se crea con su stock y se anota la Entrada en el kardex
    public void crearLote(int idMedicamento, String nroLote, LocalDate vencimiento,
                          int cantidad, int idEmpleado) {
        String sql = "INSERT INTO detalle_medicamento (nro_lote, fecha_vencimiento, stock_actual, id_medicamento) "
                   + "VALUES (?, ?, ?, ?)";
        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try {
                int idLote = 0;
                try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setString(1, nroLote);
                    ps.setDate(2, Date.valueOf(vencimiento));
                    ps.setInt(3, cantidad);
                    ps.setInt(4, idMedicamento);
                    ps.executeUpdate();
                    try (ResultSet claves = ps.getGeneratedKeys()) {
                        if (claves.next()) {
                            idLote = claves.getInt(1);
                        }
                    }
                }
                kardexRepository.registrar(con, TipoMovimiento.ENTRADA, cantidad, idLote, null, idEmpleado);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo crear el lote", e);
        }
    }

    // Lote que ya existe: se suma el stock y se anota la Entrada en el kardex
    public void sumarStock(int idLote, int cantidad, int idEmpleado) {
        String sql = "UPDATE detalle_medicamento SET stock_actual = stock_actual + ? "
                   + "WHERE id_detalle_medicamento = ?";
        try (Connection con = Conexion.obtener()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, cantidad);
                    ps.setInt(2, idLote);
                    ps.executeUpdate();
                }
                kardexRepository.registrar(con, TipoMovimiento.ENTRADA, cantidad, idLote, null, idEmpleado);
                con.commit();
            } catch (SQLException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo sumar el stock", e);
        }
    }

    public Map<Integer, String> listarCategorias() {
        String sql = "SELECT id_categoria, nombre FROM categoria ORDER BY nombre";
        Map<Integer, String> categorias = new LinkedHashMap<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                categorias.put(rs.getInt("id_categoria"), rs.getString("nombre"));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron listar las categorias", e);
        }
        return categorias;
    }
}