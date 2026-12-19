package botica.repository;

import botica.util.Dinero;
import botica.exception.AccesoDatosException;
import botica.model.reporte.DatosComprobante;
import botica.model.reporte.LineaComprobante;
import botica.util.Conexion;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ComprobanteRepository {

    private static final String SQL_CABECERA
            = "SELECT v.total, v.estado, "
            + "       CONCAT(e.nombre, ' ', e.apellido) AS vendedor, "
            + "       c.id_cliente, "
            + "       CONCAT(c.nombre, ' ', COALESCE(c.apellido, '')) AS cliente, "
            + "       c.nro_documento, td.nombre AS tipo_documento, c.direccion AS direccion_cliente, "
            + "       b.serie AS b_serie, b.numero AS b_numero, b.fecha_emision AS b_fecha, "
            + "       f.serie AS f_serie, f.numero AS f_numero, f.fecha_emision AS f_fecha "
            + "FROM venta v "
            + "JOIN empleado e ON e.id_empleado = v.id_empleado "
            + "LEFT JOIN cliente c ON c.id_cliente = v.id_cliente "
            + "LEFT JOIN tipo_documento td ON td.id_tipo_documento = c.id_tipo_documento "
            + "LEFT JOIN boleta b ON b.id_venta = v.id_venta "
            + "LEFT JOIN factura f ON f.id_venta = v.id_venta "
            + "WHERE v.id_venta = ?";

    private static final String SQL_LINEAS
            = "SELECT m.nombre, COALESCE(m.marca, '') AS marca, dv.cantidad, dv.precio_unitario, dv.subtotal "
            + "FROM detalle_venta dv "
            + "JOIN detalle_medicamento d ON d.id_detalle_medicamento = dv.id_detalle_medicamento "
            + "JOIN medicamento m ON m.id_medicamento = d.id_medicamento "
            + "WHERE dv.id_venta = ? "
            + "ORDER BY dv.id_detalle_venta";

    private static final String SQL_FORMA_PAGO
            = "SELECT mp.nombre FROM pago p "
            + "JOIN metodo_pago mp ON mp.id_metodo_pago = p.id_metodo_pago "
            + "WHERE p.id_venta = ? AND p.estado = 'Aprobado' "
            + "ORDER BY p.id_pago LIMIT 1";

    private static final String SQL_PUNTOS
            = "SELECT puntos FROM v_puntos_cliente WHERE id_cliente = ?";

    // Devuelve null si la venta no existe o todavia no tiene boleta ni factura
    public DatosComprobante buscarPorVenta(int idVenta) {
        try (Connection cn = Conexion.obtener()) {
            String tipo;
            String serie;
            int numero;
            LocalDateTime fecha;
            String estado;
            String vendedor;
            Integer idCliente;
            String cliente;
            String nroDocumento;
            String tipoDocumento;
            String direccion;
            double total;

            try (PreparedStatement ps = cn.prepareStatement(SQL_CABECERA)) {
                ps.setInt(1, idVenta);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) {
                        return null;
                    }
                    String bSerie = rs.getString("b_serie");
                    String fSerie = rs.getString("f_serie");
                    if (fSerie != null) {
                        tipo = "FACTURA";
                        serie = fSerie;
                        numero = rs.getInt("f_numero");
                        fecha = aFecha(rs.getTimestamp("f_fecha"));
                    } else if (bSerie != null) {
                        tipo = "BOLETA";
                        serie = bSerie;
                        numero = rs.getInt("b_numero");
                        fecha = aFecha(rs.getTimestamp("b_fecha"));
                    } else {
                        return null;
                    }
                    total = Dinero.de(rs.getBigDecimal("total")).aDouble();
                    estado = rs.getString("estado");
                    vendedor = rs.getString("vendedor");
                    int idCli = rs.getInt("id_cliente");
                    idCliente = rs.wasNull() ? null : idCli;
                    cliente = rs.getString("cliente");
                    nroDocumento = rs.getString("nro_documento");
                    tipoDocumento = rs.getString("tipo_documento");
                    direccion = rs.getString("direccion_cliente");
                }
            }

            List<LineaComprobante> lineas = new ArrayList<>();
            try (PreparedStatement ps = cn.prepareStatement(SQL_LINEAS)) {
                ps.setInt(1, idVenta);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        lineas.add(new LineaComprobante(
                                rs.getInt("cantidad"),
                                rs.getString("nombre"),
                                rs.getString("marca"),
                                Dinero.de(rs.getBigDecimal("precio_unitario")).aDouble(),
                                Dinero.de(rs.getBigDecimal("subtotal")).aDouble()));
                    }
                }
            }

            String formaPago = "-";
            try (PreparedStatement ps = cn.prepareStatement(SQL_FORMA_PAGO)) {
                ps.setInt(1, idVenta);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        formaPago = rs.getString("nombre");
                    }
                }
            }

            Integer puntos = null;
            if (idCliente != null) {
                try (PreparedStatement ps = cn.prepareStatement(SQL_PUNTOS)) {
                    ps.setInt(1, idCliente);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            puntos = rs.getInt("puntos");
                        }
                    }
                }
            }

            return new DatosComprobante(tipo, serie, numero, fecha, estado, vendedor, cliente,
                    tipoDocumento, nroDocumento, puntos, formaPago, total, lineas, direccion);
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo leer el comprobante de la venta " + idVenta, e);
        }
    }

    private LocalDateTime aFecha(Timestamp t) {
        return t == null ? null : t.toLocalDateTime();
    }
}