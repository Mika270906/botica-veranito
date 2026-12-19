package botica.repository;

import botica.exception.AccesoDatosException;
import botica.model.reporte.ResumenComprobantes;
import botica.util.Conexion;
import botica.util.Dinero;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Datos reales para los archivos de SUNAT, DIGEMID e inventario (se exportan a Excel; no se envían). */
public class ReporteEnviosRepository {

    private static final DateTimeFormatter FMT_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FMT_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // Boletas y facturas juntas, con el cliente de la venta
    private static final String COMPROBANTES =
            "SELECT 'Boleta' AS tipo, b.serie, b.numero, b.fecha_emision, b.total, b.anulada, "
          + "       c.nro_documento, TRIM(CONCAT(c.nombre, ' ', COALESCE(c.apellido, ''))) AS cliente "
          + "FROM boleta b JOIN venta v ON v.id_venta = b.id_venta "
          + "LEFT JOIN cliente c ON c.id_cliente = v.id_cliente "
          + "WHERE b.fecha_emision >= ? AND b.fecha_emision < ? "
          + "UNION ALL "
          + "SELECT 'Factura', f.serie, f.numero, f.fecha_emision, f.total, f.anulada, "
          + "       c.nro_documento, TRIM(CONCAT(c.nombre, ' ', COALESCE(c.apellido, ''))) "
          + "FROM factura f JOIN venta v ON v.id_venta = f.id_venta "
          + "LEFT JOIN cliente c ON c.id_cliente = v.id_cliente "
          + "WHERE f.fecha_emision >= ? AND f.fecha_emision < ?";

    /** Resumen de boletas de un día (resumen diario de boletas). */
    public ResumenComprobantes resumenBoletasDia(LocalDate dia) {
        String sql = "SELECT COUNT(*) AS total, COALESCE(SUM(anulada = 0), 0) AS emitidas, "
                   + "COALESCE(SUM(anulada = 1), 0) AS anuladas, "
                   + "COALESCE(SUM(CASE WHEN anulada = 0 THEN total ELSE 0 END), 0) AS monto "
                   + "FROM boleta WHERE fecha_emision >= ? AND fecha_emision < ?";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setTimestamp(1, Timestamp.valueOf(dia.atStartOfDay()));
            ps.setTimestamp(2, Timestamp.valueOf(dia.plusDays(1).atStartOfDay()));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new ResumenComprobantes(rs.getInt("total"), rs.getInt("emitidas"),
                        rs.getInt("anuladas"), rs.getBigDecimal("monto").doubleValue());
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo leer el resumen de boletas", e);
        }
    }

    /** Resumen de boletas y facturas de un mes. */
    public ResumenComprobantes resumenMes(YearMonth mes) {
        String sql = "SELECT COUNT(*) AS total, COALESCE(SUM(t.anulada = 0), 0) AS emitidas, "
                   + "COALESCE(SUM(t.anulada = 1), 0) AS anuladas, "
                   + "COALESCE(SUM(CASE WHEN t.anulada = 0 THEN t.total ELSE 0 END), 0) AS monto "
                   + "FROM (" + COMPROBANTES + ") t";
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ponerRangoMes(ps, mes);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new ResumenComprobantes(rs.getInt("total"), rs.getInt("emitidas"),
                        rs.getInt("anuladas"), rs.getBigDecimal("monto").doubleValue());
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo leer el resumen del mes", e);
        }
    }

    /** Registro de ventas de un mes: una fila por comprobante, con gravada e IGV. */
    public List<String[]> registroVentasMes(YearMonth mes) {
        String sql = COMPROBANTES + " ORDER BY fecha_emision, tipo, numero";
        List<String[]> filas = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ponerRangoMes(ps, mes);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    boolean anulada = rs.getBoolean("anulada");
                    Dinero total = Dinero.de(rs.getBigDecimal("total"));
                    Dinero[] partes = total.separarIgv();
                    filas.add(new String[]{
                        rs.getTimestamp("fecha_emision").toLocalDateTime().format(FMT_FECHA_HORA),
                        rs.getString("tipo"),
                        rs.getString("serie") + "-" + String.format("%06d", rs.getInt("numero")),
                        nz(rs.getString("nro_documento")),
                        rs.getString("cliente") == null || rs.getString("cliente").isBlank()
                                ? "Cliente varios" : rs.getString("cliente"),
                        partes[0].aBigDecimal().toPlainString(),
                        partes[1].aBigDecimal().toPlainString(),
                        total.aBigDecimal().toPlainString(),
                        anulada ? "Anulado" : "Emitido"});
                }
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo leer el registro de ventas", e);
        }
        return filas;
    }

    /** Boletas de un día, para el CSV del resumen diario. */
    public List<String[]> boletasDelDia(LocalDate dia) {
        List<String[]> filas = new ArrayList<>();
        for (String[] f : registroVentasMes(YearMonth.from(dia))) {
            if (f[1].equals("Boleta") && f[0].startsWith(dia.format(FMT_FECHA))) {
                filas.add(f);
            }
        }
        return filas;
    }

    /** Meses que tienen comprobantes, del más reciente al más antiguo. */
    public List<YearMonth> mesesConComprobantes() {
        String sql = "SELECT DISTINCT DATE_FORMAT(fecha_emision, '%Y-%m') AS mes FROM "
                   + "(SELECT fecha_emision FROM boleta UNION ALL SELECT fecha_emision FROM factura) t "
                   + "ORDER BY mes DESC";
        List<YearMonth> meses = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                meses.add(YearMonth.parse(rs.getString("mes")));
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron leer los meses", e);
        }
        return meses;
    }

    /** Catálogo con precios para el observatorio de precios de DIGEMID. */
    public List<String[]> preciosDigemid() {
        String sql = "SELECT codigo_barras, nombre, concentracion, presentacion, principio_activo, "
                   + "registro_sanitario, precio FROM medicamento ORDER BY nombre, concentracion";
        List<String[]> filas = new ArrayList<>();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                filas.add(new String[]{
                    nz(rs.getString("codigo_barras")),
                    rs.getString("nombre"),
                    rs.getString("concentracion"),
                    rs.getString("presentacion"),
                    rs.getString("principio_activo"),
                    nz(rs.getString("registro_sanitario")),
                    rs.getBigDecimal("precio").toPlainString()});
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo leer el catálogo de precios", e);
        }
        return filas;
    }

    /** Lotes con stock, del que vence primero al último. */
    public List<String[]> lotesYVencimientos() {
        String sql = "SELECT m.nombre, m.concentracion, d.nro_lote, d.fecha_vencimiento, d.stock_actual "
                   + "FROM detalle_medicamento d JOIN medicamento m ON m.id_medicamento = d.id_medicamento "
                   + "WHERE d.stock_actual > 0 ORDER BY d.fecha_vencimiento, m.nombre";
        List<String[]> filas = new ArrayList<>();
        LocalDate hoy = LocalDate.now();
        try (Connection con = Conexion.obtener();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                LocalDate vence = rs.getDate("fecha_vencimiento").toLocalDate();
                filas.add(new String[]{
                    rs.getString("nombre") + " " + rs.getString("concentracion"),
                    rs.getString("nro_lote"),
                    vence.format(FMT_FECHA),
                    String.valueOf(rs.getInt("stock_actual")),
                    vence.isBefore(hoy) ? "Vencido" : "Vigente"});
            }
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudieron leer los lotes", e);
        }
        return filas;
    }

    private static void ponerRangoMes(PreparedStatement ps, YearMonth mes) throws SQLException {
        Timestamp desde = Timestamp.valueOf(mes.atDay(1).atStartOfDay());
        Timestamp hasta = Timestamp.valueOf(mes.plusMonths(1).atDay(1).atStartOfDay());
        ps.setTimestamp(1, desde);
        ps.setTimestamp(2, hasta);
        ps.setTimestamp(3, desde);
        ps.setTimestamp(4, hasta);
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }
}
